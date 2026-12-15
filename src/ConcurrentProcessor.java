import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public class ConcurrentProcessor {
    public static class Batchresult{
        private List<RescueIncident> succeded = new ArrayList<>();
        private List<String> errors = new ArrayList<>();

        public List<RescueIncident> getSucceded(){
            return succeded;
        }
        public List<String> getErrors(){
            return errors;
        }
    }
    private IncidentManager manager;
    private int threadCount;

    public ConcurrentProcessor(IncidentManager manager, int threadCount){
        this.manager = manager;
        this.threadCount = Math.max(1,threadCount);
    }

    public Batchresult processReports (List<IncidentRequest> requests) throws InterruptedException, RescueException{
        ExecutorService pool = Executors.newFixedThreadPool((threadCount);
        List<Future<RescueIncident>> futures = new ArrayList<>();
        try {
            for (IncidentRequest r : requests){
                futures.add(pool.submit(() -> manager.reportIncident(r,false)));
            }
            Batchresult result = new Batchresult();
            for (int i =0; i<futures.size(); i++){
                try {
                    result.succeded.add(futures.get(i).get());
                }catch (ExecutionException e){
                    String message = "Report " +(i+1)+ "rejected: "+e.getCause().getMessage();
                    result.errors.add(message);
                    AppLogger.get().warning(message);
                }
            }
            manager.saveIncidents();
            return result;
        }finally {
            shutdown(pool);
        }
        return scores;
    }


    public Map<String, List<MatchEvaluation>> searcchTeamsForPending() InterruptedException{
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        Map<String, List<MatchEvaluation>> results = new ConcurrentHashMap<>();
        List<Callable<Void>> tasks = new ArrayList<>();
        for (RescueIncident incident : manager.getPendingIncidents()){
            tasks.add(() -> {
                results.put(incident.getIncidentID()),manager.getMatcher.findSuitableTeams(incident,manager.getTeams()));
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
        } finally{
                shutdown(pool);
            }
            return results;
        }

        private void shutdown(ExecutorService pool) throws InterruptedException{
            pool.shutdown();
            if (!pool.awaitTermination(30,TimeUnit.SECONDS)){
                pool.shutdownNow();
            }
        }
    }
