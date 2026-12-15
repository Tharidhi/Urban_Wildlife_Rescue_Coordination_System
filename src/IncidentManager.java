
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;


    public class IncidentManager {
        private  Map<String, RescueIncident> incidents = new ConcurrentHashMap<>();
        private  Map<String, RescueTeam> teams = new ConcurrentHashMap<>();
        private  AtomicInteger idCounter = new AtomicInteger(0);
        private  List<String> loadWarnings = new CopyOnWriteArrayList<>();

        private  FileManager fileManager;
        private  PriorityCalculator calculator;
        private  TeamMatcher matcher;

        public IncidentManager(FileManager fileManager, PriorityCalculator calculator, TeamMatcher matcher) {
            this.fileManager = fileManager;
            this.calculator = calculator;
            this.matcher = matcher;
        }


        public synchronized void loadData() throws FileOperationException {
            incidents.clear();
            teams.clear();
            loadWarnings.clear();
            idCounter.set(0);

            LoadResult<RescueTeam> teamResult = fileManager.loadTeams();
            for (RescueTeam t : teamResult.getItems()) {
                teams.put(t.getTeamId(), t);
            }
            loadWarnings.addAll(teamResult.getErrors());

            LoadResult<RescueIncident> incidentResult = fileManager.loadIncidents(teams);
            for (RescueIncident i : incidentResult.getItems()) {
                incidents.put(i.getIncidentId(), i);
                updateCounter(i.getIncidentId());
                RescueTeam team = i.getAssignedTeam();
                if (team != null && (i.getStatus() == IncidentStatus.ASSIGNED || i.getStatus() == IncidentStatus.IN_PROGRESS)) {
                    try {
                        team.assignIncident(i.getIncidentId());
                    } catch (RescueException e) {
                        loadWarnings.add("Incident " + i.getIncidentId() + " exceeds the workload limit of team "
                                + team.getTeamId() + ": " + e.getMessage());
                    }
                }
            }
            loadWarnings.addAll(incidentResult.getErrors());
            AppLogger.get().info("System loaded: " + teams.size() + " teams, " + incidents.size() + " incidents, "
                    + loadWarnings.size() + " warnings");
        }

        private void updateCounter(String incidentId) {
            if (incidentId.startsWith("INC-")) {
                try {
                    int n = Integer.parseInt(incidentId.substring(4));
                    idCounter.accumulateAndGet(n, Math::max);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        public List<String> getLoadWarnings() {
            return new ArrayList<>(loadWarnings);
        }


        public RescueIncident reportIncident(IncidentRequest request, boolean autosave) throws RescueException {
            Validator.validateContact(request.getReporterName(), request.getReporterPhone(), request.getReporterEmail());
            Animal animal = AnimalFactory.create(request.getAnimalType(), Condition.fromString(request.getCondition()));
            String location = Validator.validateLocation(request.getLocation());
            if (request.getNumberOfAnimals() < 1) {
                throw new InvalidInputException("Number of animals must be at least 1.");
            }
            Reporter reporter = new Reporter(request.getReporterName(), request.getReporterPhone(), request.getReporterEmail());
            String id = String.format("INC-%04d", idCounter.incrementAndGet());
            RescueIncident incident = new RescueIncident(id, animal, request.getNumberOfAnimals(), location,
                    request.isImmediateDanger(), Validator.parseRequirements(request.getSpecialRequirements()),
                    reporter, LocalDateTime.now());
            incident.setPriority(calculator.calculateScore(incident));
            if (incidents.putIfAbsent(id, incident) != null) {
                throw new DuplicateIncidentException("Duplicate incident ID " + id);
            }
            AppLogger.get().info("Incident reported: " + incident + " priority " + incident.getPriorityCategory()
                    + " (" + incident.getPriorityScore() + ")");
            if (autosave) {
                saveIncidents();
            }
            return incident;
        }

        public RescueIncident reportIncident(IncidentRequest request) throws RescueException {
            return reportIncident(request, true);
        }


        public RescueIncident assessPriority(String incidentId) throws RescueException {
            RescueIncident incident = getIncident(incidentId);
            incident.setPriority(calculator.calculateScore(incident));
            AppLogger.get().info("Priority assessed for " + incidentId + ": " + incident.getPriorityCategory()
                    + " (" + incident.getPriorityScore() + ")");
            saveIncidents();
            return incident;
        }


        public List<MatchEvaluation> searchSuitableTeams(String incidentId) throws RescueException {
            RescueIncident incident = getIncident(incidentId);
            if (!incident.isPending()) {
                throw new InvalidInputException("Incident " + incidentId + " is already " + incident.getStatus().getLabel()
                        + "; teams can only be searched for pending incidents.");
            }
            List<MatchEvaluation> matches = matcher.findSuitableTeams(incident, teams.values());
            IncidentStatus newStatus = matches.isEmpty() ? IncidentStatus.PENDING_ASSIGNMENT : IncidentStatus.PENDING;
            if (incident.getStatus() != newStatus) {
                incident.setStatus(newStatus);
                AppLogger.get().info("Incident " + incidentId + " is now " + newStatus.getLabel());
                saveIncidents();
            }
            return matches;
        }


        public List<MatchEvaluation> explainTeams(String incidentId) throws RescueException {
            return matcher.evaluateAll(getIncident(incidentId), teams.values());
        }


        public synchronized RescueIncident assignTeam(String incidentId, String teamId) throws RescueException {
            RescueIncident incident = getIncident(incidentId);
            RescueTeam team = getTeam(teamId);
            if (!incident.isPending()) {
                throw new InvalidInputException("Incident " + incidentId + " is already " + incident.getStatus().getLabel() + ".");
            }
            if (!incident.isAssessed()) {
                incident.setPriority(calculator.calculateScore(incident));
            }
            matcher.verifyAssignable(team, incident);
            checkPriorityConflict(incident, team);
            performAssignment(incident, team);
            saveIncidents();
            return incident;
        }

        private void performAssignment(RescueIncident incident, RescueTeam team) throws RescueException {
            team.assignIncident(incident.getIncidentId());
            incident.setAssignedTeam(team);
            incident.setStatus(IncidentStatus.ASSIGNED);
            AppLogger.get().info("Incident " + incident.getIncidentId() + " assigned to team " + team.getTeamId());
        }


        private void checkPriorityConflict(RescueIncident incident, RescueTeam team) throws PriorityConflictException {
            if (team.getMaxSimultaneousIncidents() - team.getCurrentIncidents() > 1) {
                return;
            }
            List<RescueTeam> others = new ArrayList<>(teams.values());
            others.remove(team);
            for (RescueIncident other : getPendingIncidents()) {
                if (other.equals(incident) || !other.isAssessed()) {
                    continue;
                }
                boolean higher = other.getPriorityCategory().ordinal() < incident.getPriorityCategory().ordinal();
                if (higher && matcher.evaluate(team, other).isSuitable()
                        && matcher.findSuitableTeams(other, others).isEmpty()) {
                    throw new PriorityConflictException("Team " + team.getTeamId() + " is needed for " + other.getIncidentId()
                            + " (" + other.getPriorityCategory().getLabel() + ", no other suitable team). Assign the higher "
                            + "priority incident first.");
                }
            }
        }


        public synchronized RescueIncident updateStatus(String incidentId, String newStatusText) throws RescueException {
            RescueIncident incident = getIncident(incidentId);
            IncidentStatus target = IncidentStatus.fromString(newStatusText);
            IncidentStatus current = incident.getStatus();
            boolean valid = (current == IncidentStatus.ASSIGNED && target == IncidentStatus.IN_PROGRESS)
                    || (current == IncidentStatus.IN_PROGRESS && target == IncidentStatus.COMPLETED);
            if (!valid) {
                String hint = incident.isPending() ? " Assign a team first." : "";
                throw new InvalidInputException("Cannot change " + incidentId + " from " + current.getLabel() + " to "
                        + target.getLabel() + "." + hint);
            }
            incident.setStatus(target);
            if (target == IncidentStatus.COMPLETED && incident.getAssignedTeam() != null) {
                incident.getAssignedTeam().releaseIncident(incidentId);
            }
            AppLogger.get().info("Incident " + incidentId + " status " + current + " -> " + target);
            saveIncidents();
            return incident;
        }


        public synchronized void registerTeam(RescueTeam team) throws RescueException {
            if (teams.putIfAbsent(team.getTeamId(), team) != null) {
                throw new InvalidTeamException("A team with ID " + team.getTeamId() + " already exists.");
            }
            AppLogger.get().info("Team registered: " + team);
            saveTeams();
        }

        public synchronized void setTeamAvailability(String teamId, boolean available) throws RescueException {
            RescueTeam team = getTeam(teamId);
            team.setStatus(available ? TeamStatus.AVAILABLE : TeamStatus.UNAVAILABLE);
            AppLogger.get().info("Team " + teamId + " set to " + team.getStatus());
            saveTeams();
        }


        public synchronized List<String> autoAssignPending() throws RescueException {
            List<String> messages = new ArrayList<>();
            for (RescueIncident incident : getPendingIncidents()) {
                List<MatchEvaluation> matches = matcher.findSuitableTeams(incident, teams.values());
                if (matches.isEmpty()) {
                    incident.setStatus(IncidentStatus.PENDING_ASSIGNMENT);
                    messages.add(incident.getIncidentId() + " (" + label(incident) + "): no suitable team - Pending Assignment");
                } else {
                    RescueTeam best = matches.get(0).getTeam();
                    performAssignment(incident, best);
                    messages.add(incident.getIncidentId() + " (" + label(incident) + "): assigned to " + best.getTeamId()
                            + " " + best.getTeamName());
                }
            }
            saveIncidents();
            return messages;
        }

        private String label(RescueIncident i) {
            return i.isAssessed() ? i.getPriorityCategory().getLabel() : "not assessed";
        }


        public String generateReport() throws FileOperationException {
            String text = buildReport();
            String path = fileManager.saveReport(text);
            return text + "\nReport saved to: " + path;
        }

        public String buildReport() {
            List<RescueIncident> all = getAllIncidents();
            Map<IncidentStatus, Integer> counts = new EnumMap<>(IncidentStatus.class);
            for (IncidentStatus s : IncidentStatus.values()) {
                counts.put(s, 0);
            }
            for (RescueIncident i : all) {
                counts.merge(i.getStatus(), 1, Integer::sum);
            }
            StringBuilder sb = new StringBuilder();
            sb.append("==============================================================\n");
            sb.append("  URBAN WILDLIFE RESCUE - INCIDENT REPORT\n");
            sb.append("  Generated: ").append(LocalDateTime.now().toString().replace('T', ' ').substring(0, 19)).append('\n');
            sb.append("==============================================================\n");
            sb.append("Total incidents      : ").append(all.size()).append('\n');
            sb.append("Completed            : ").append(counts.get(IncidentStatus.COMPLETED)).append('\n');
            sb.append("In progress          : ").append(counts.get(IncidentStatus.IN_PROGRESS)).append('\n');
            sb.append("Assigned             : ").append(counts.get(IncidentStatus.ASSIGNED)).append('\n');
            sb.append("Pending assignment   : ").append(counts.get(IncidentStatus.PENDING_ASSIGNMENT)).append('\n');
            sb.append("Pending              : ").append(counts.get(IncidentStatus.PENDING)).append('\n');

            sb.append("\n--- COMPLETED INCIDENTS ---\n");
            appendRows(sb, filter(all, IncidentStatus.COMPLETED));
            sb.append("\n--- ACTIVE INCIDENTS (assigned / in progress) ---\n");
            List<RescueIncident> active = filter(all, IncidentStatus.ASSIGNED);
            active.addAll(filter(all, IncidentStatus.IN_PROGRESS));
            appendRows(sb, active);
            sb.append("\n--- PENDING INCIDENTS (most urgent first) ---\n");
            appendRows(sb, getPendingIncidents());
            return sb.toString();
        }

        private List<RescueIncident> filter(Collection<RescueIncident> all, IncidentStatus status) {
            List<RescueIncident> out = new ArrayList<>();
            for (RescueIncident i : all) {
                if (i.getStatus() == status) {
                    out.add(i);
                }
            }
            out.sort(Comparator.naturalOrder());
            return out;
        }

        private void appendRows(StringBuilder sb, List<RescueIncident> rows) {
            if (rows.isEmpty()) {
                sb.append("(none)\n");
                return;
            }
            sb.append(String.format("%-9s %-22s %-9s %-26s %-10s %-18s%n", "ID", "Animal", "Priority", "Location", "Team", "Status"));
            for (RescueIncident i : rows) {
                String loc = i.getLocation().length() > 25 ? i.getLocation().substring(0, 24) + "~" : i.getLocation();
                sb.append(String.format("%-9s %-22s %-9s %-26s %-10s %-18s%n", i.getIncidentId(),
                        i.getAnimal().describe() + " x" + i.getNumberOfAnimals(),
                        i.isAssessed() ? i.getPriorityCategory().getLabel() : "-", loc,
                        i.getAssignedTeam() == null ? "-" : i.getAssignedTeam().getTeamId(), i.getStatus().getLabel()));
            }
        }

        //  queries

        public RescueIncident getIncident(String incidentId) throws IncidentNotFoundException {
            RescueIncident i = incidentId == null ? null : incidents.get(incidentId.trim().toUpperCase());
            if (i == null) {
                throw new IncidentNotFoundException("No incident found with ID '" + incidentId + "'.");
            }
            return i;
        }

        public RescueTeam getTeam(String teamId) throws InvalidTeamException {
            RescueTeam t = teamId == null ? null : teams.get(teamId.trim());
            if (t == null) {
                t = teamId == null ? null : teams.get(teamId.trim().toUpperCase());
            }
            if (t == null) {
                throw new InvalidTeamException("No team found with ID '" + teamId + "'.");
            }
            return t;
        }

        public List<RescueIncident> getAllIncidents() {
            List<RescueIncident> list = new ArrayList<>(incidents.values());
            list.sort(Comparator.comparing(RescueIncident::getIncidentId));
            return list;
        }


        public List<RescueIncident> getPendingIncidents() {
            List<RescueIncident> list = new ArrayList<>();
            for (RescueIncident i : incidents.values()) {
                if (i.isPending()) {
                    list.add(i);
                }
            }
            list.sort(Comparator.naturalOrder());
            return list;
        }

        public List<RescueTeam> getTeams() {
            List<RescueTeam> list = new ArrayList<>(teams.values());
            list.sort(Comparator.comparing(RescueTeam::getTeamId));
            return list;
        }

        public PriorityCalculator getCalculator() {
            return calculator;
        }

        public TeamMatcher getMatcher() {
            return matcher;
        }

        //  persistence

        public void saveIncidents() throws FileOperationException {
            fileManager.saveIncidents(incidents.values());
        }

        public void saveTeams() throws FileOperationException {
            fileManager.saveTeams(teams.values());
        }
    }


