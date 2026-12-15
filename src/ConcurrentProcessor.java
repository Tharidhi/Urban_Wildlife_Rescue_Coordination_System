import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;


public class ConcurrentProcessor {

    public static class BatchResult {
        private final List<RescueIncident> succeeded = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        public List<RescueIncident> getSucceeded() {
            return succeeded;
        }

        public List<String> getErrors() {
            return errors;
        }
    }

    private final IncidentManager manager;
    private final int threadCount;

    public ConcurrentProcessor(IncidentManager manager, int threadCount) {
        this.manager = manager;
        this.threadCount = Math.max(1, threadCount);
    }

    public BatchResult processReports(List<IncidentRequest> requests) throws InterruptedException, RescueException {
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        List<Future<RescueIncident>> futures = new ArrayList<>();
        try {
            for (IncidentRequest r : requests) {
                futures.add(pool.submit(() -> manager.reportIncident(r, false)));
            }
            BatchResult result = new BatchResult();
            for (int i = 0; i < futures.size(); i++) {
                try {
                    result.succeeded.add(futures.get(i).get());
                } catch (ExecutionException e) {
                    String message = "Report " + (i + 1) + " rejected: " + e.getCause().getMessage();
                    result.errors.add(message);
                    AppLogger.get().warning(message);
                }
            }
            manager.saveIncidents();
            return result;
        } finally {
            shutdown(pool);
        }
    }


    public Map<String, Integer> calculatePriorities(List<RescueIncident> incidents) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        Map<String, Integer> scores = new ConcurrentHashMap<>();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (RescueIncident incident : incidents) {
            tasks.add(() -> {
                int score = manager.getCalculator().calculateScore(incident);
                incident.setPriority(score);
                scores.put(incident.getIncidentID(), score);
                return null;
            });
        }
        try {
            for (Future<Void> f : pool.invokeAll(tasks)) {
                try {
                    f.get();
                } catch (ExecutionException e) {
                    AppLogger.get().warning("Priority calculation failed: " + e.getCause().getMessage());
                }
            }
        } finally {
            shutdown(pool);
        }
        return scores;
    }


    public Map<String, List<MatchEvaluation>> searchTeamsForPending() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        Map<String, List<MatchEvaluation>> results = new ConcurrentHashMap<>();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (RescueIncident incident : manager.getPendingIncidents()) {
            tasks.add(() -> {
                results.put(incident.getIncidentID(), manager.getMatcher().findSuitableTeams(incident, manager.getTeams()));
                return null;
            });
        }
        try {
            for (Future<Void> f : pool.invokeAll(tasks)) {
                try {
                    f.get();
                } catch (ExecutionException e) {
                    AppLogger.get().warning("Team search failed: " + e.getCause().getMessage());
                }
            }
        } finally {
            shutdown(pool);
        }
        return results;
    }

    private void shutdown(ExecutorService pool) throws InterruptedException {
        pool.shutdown();
        if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}