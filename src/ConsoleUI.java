
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;


    public class ConsoleUI {
        private static class InputClosedException extends RuntimeException {
            private static  long serialVersionUID = 1L;
        }

        private  IncidentManager manager;
        private  RescueCoordinator coordinator;
        private  ConcurrentProcessor processor;
        private  Scanner in = new Scanner(System.in);

        public ConsoleUI(IncidentManager manager, RescueCoordinator coordinator, ConcurrentProcessor processor) {
            this.manager = manager;
            this.coordinator = coordinator;
            this.processor = processor;
        }

        public void run() {
            System.out.println();
            System.out.println("=== Urban Wildlife Rescue Coordination System ===");
            for (String w : manager.getLoadWarnings()) {
                System.out.println("  [data warning] " + w);
            }
            try {
                boolean running = true;
                while (running) {
                    printMenu();
                    String choice = prompt("Choose an option");
                    try {
                        switch (choice) {
                            case "1": reportIncident(); break;
                            case "2": viewIncident(); break;
                            case "3": assessPriority(); break;
                            case "4": registerTeam(); break;
                            case "5": searchTeams(); break;
                            case "6": assignTeam(); break;
                            case "7": updateStatus(); break;
                            case "8": generateReport(); break;
                            case "9": listTeams(); break;
                            case "10": processQueue(); break;
                            case "11": concurrencyDemo(); break;
                            case "12": setTeamAvailability(); break;
                            case "0": running = false; break;
                            default: System.out.println("  Unknown option '" + choice + "'.");
                        }
                    } catch (RescueException e) {
                        System.out.println("  ERROR: " + e.getMessage());
                        AppLogger.get().warning("Operation failed: " + e.getMessage());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        running = false;
                    }
                }
            } catch (InputClosedException e) {
                System.out.println("\n(input closed)");
            }
            System.out.println("Goodbye.");
        }

        private void printMenu() {
            System.out.println();
            System.out.println("--------------------- MENU ---------------------");
            System.out.println(" 1  Report incident            (Reporter)");
            System.out.println(" 2  View incident(s)");
            System.out.println(" 3  Assess incident priority   (Coordinator)");
            System.out.println(" 4  Register rescue team       (Coordinator)");
            System.out.println(" 5  Search available teams     (Coordinator)");
            System.out.println(" 6  Assign rescue team         (Coordinator)");
            System.out.println(" 7  Update incident status     (Rescue team)");
            System.out.println(" 8  Generate rescue report     (Coordinator)");
            System.out.println(" 9  List rescue teams");
            System.out.println("10  Auto-assign pending queue  (critical first)");
            System.out.println("11  Concurrent processing demo");
            System.out.println("12  Set team availability");
            System.out.println(" 0  Exit");
        }

        //  actions

        private void reportIncident() throws RescueException {
            System.out.println("-- Report incident --");
            String name = prompt("Your name");
            String phone = prompt("Phone (blank if none)");
            String email = prompt("Email (blank if none)");
            String type = prompt("Animal type (bird / reptile / mammal / amphibian)");
            String condition = prompt("Condition (injured / trapped / displaced / abandoned)");
            String location = prompt("Approximate location");
            int count = Validator.parsePositiveInt("Number of animals", prompt("Number of animals"));
            boolean danger = Validator.parseYesNo("Immediate danger", prompt("Immediate danger? (yes/no)"));
            String special = prompt("Special requirements, comma separated (e.g. climbing equipment, animal carrier; blank if none)");
            RescueIncident incident = manager.reportIncident(new IncidentRequest(name, phone, email, type, condition,
                    location, count, danger, special));
            System.out.println("  Incident reported. Your incident ID is " + incident.getIncidentID());
            System.out.println("  Priority: " + incident.getPriorityCategory().getLabel() + " (score " + incident.getPriorityScore() + ")");
        }

        private void viewIncident() throws RescueException {
            String id = prompt("Incident ID (blank to list all)");
            if (id.isEmpty()) {
                printIncidentTable(manager.getAllIncidents());
            } else {
                System.out.println(manager.getIncident(id).getDetails());
            }
        }

        private void assessPriority() throws RescueException {
            RescueIncident i = coordinator.assessPriority(prompt("Incident ID"));
            System.out.println("  " + i.getIncidentID() + " priority: " + i.getPriorityCategory().getLabel()
                    + " (score " + i.getPriorityScore() + ")");
        }

        private void registerTeam() throws RescueException {
            System.out.println("-- Register rescue team --");
            String id = prompt("Team ID");
            String name = prompt("Team name");
            List<String> members = Validator.splitList(prompt("Members (separate with ;)"), ";");
            Set<AnimalType> categories = EnumSet.noneOf(AnimalType.class);
            for (String c : Validator.splitList(prompt("Animal categories (e.g. bird;mammal)"), ";")) {
                categories.add(AnimalType.fromString(c));
            }
            List<String> skills = Validator.splitList(prompt("Rescue skills (e.g. bird handling;first aid)"), ";");
            System.out.println("  Equipment format: name|TYPE|quantity|bird/mammal   e.g. Climbing kit|CLIMBING|1|bird/mammal");
            List<Equipment> equipment = new ArrayList<>();
            int n = 1;
            for (String spec : Validator.splitList(prompt("Equipment (separate with ;)"), ";")) {
                equipment.add(Equipment.fromSpec(id + "-EQ" + n++, spec));
            }
            TeamStatus status = TeamStatus.fromString(prompt("Status (available / unavailable)"));
            int max = Validator.parsePositiveInt("Maximum simultaneous incidents", prompt("Maximum simultaneous incidents"));
            coordinator.registerTeam(new RescueTeam(id, name, members, categories, skills, equipment, status, max));
            System.out.println("  Team " + id + " registered.");
        }

        private void searchTeams() throws RescueException {
            String id = prompt("Incident ID");
            RescueIncident incident = manager.getIncident(id);
            List<MatchEvaluation> matches = coordinator.searchTeams(id);
            if (matches.isEmpty()) {
                System.out.println("  No suitable team available. " + incident.getIncidentID() + " is now: "
                        + incident.getStatus().getLabel());
                System.out.println("  Why each team was rejected:");
                for (MatchEvaluation m : manager.explainTeams(id)) {
                    System.out.println("    " + m.getTeam().getTeamID() + " " + m.getTeam().getTeamName() + ": "
                            + String.join("; ", m.getProblems()));
                }
                return;
            }
            System.out.println("  Suitable teams (best first):");
            System.out.printf("  %-6s %-28s %-6s %-9s%n", "Team", "Name", "Score", "Workload");
            for (MatchEvaluation m : matches) {
                RescueTeam t = m.getTeam();
                System.out.printf("  %-6s %-28s %-6d %d/%d%n", t.getTeamID(), t.getTeamName(), m.getScore(),
                        t.getCurrentIncidents(), t.getMaxSimultaneousIncidents());
            }
        }

        private void assignTeam() throws RescueException {
            String incidentId = prompt("Incident ID");
            String teamId = prompt("Team ID");
            RescueIncident i = coordinator.assignTeam(incidentId, teamId);
            System.out.println("  " + i.getIncidentID() + " assigned to " + i.getAssignedTeam().getTeamID() + " "
                    + i.getAssignedTeam().getTeamName());
        }

        private void updateStatus() throws RescueException {
            String id = prompt("Incident ID");
            String status = prompt("New status (in progress / completed)");
            RescueIncident i = coordinator.updateStatus(id, status);
            System.out.println("  " + i.getIncidentID() + " is now " + i.getStatus().getLabel());
        }

        private void generateReport() throws RescueException {
            System.out.println(coordinator.generateReport());
        }

        private void listTeams() {
            System.out.printf("%-6s %-28s %-12s %-9s %s%n", "ID", "Name", "Status", "Workload", "Categories / skills");
            for (RescueTeam t : manager.getTeams()) {
                System.out.printf("%-6s %-28s %-12s %d/%-7d %s | %s%n", t.getTeamID(), t.getTeamName(), t.getStatus().getLabel(),
                        t.getCurrentIncidents(), t.getMaxSimultaneousIncidents(), t.getAnimalCategories(),
                        String.join(", ", t.getRescueSkills()));
                System.out.println("       Equipment: " + t.getEquipment());
            }
        }

        private void processQueue() throws RescueException {
            List<String> log = coordinator.processPendingQueue();
            if (log.isEmpty()) {
                System.out.println("  No pending incidents.");
            }
            for (String line : log) {
                System.out.println("  " + line);
            }
        }

        private void setTeamAvailability() throws RescueException {
            String id = prompt("Team ID");
            boolean available = Validator.parseYesNo("Available", prompt("Make team available? (yes = available, no = unavailable)"));
            manager.setTeamAvailability(id, available);
            System.out.println("  Team " + id + " is now " + manager.getTeam(id).getStatus().getLabel());
        }

        private void concurrencyDemo() throws RescueException, InterruptedException {
            String confirm = prompt("This adds 12 simulated reports to the data files. Continue? (yes/no)");
            if (!Validator.parseYesNo("Answer", confirm)) {
                return;
            }
            String[] types = {"bird", "mammal", "reptile", "amphibian"};
            String[] conditions = {"injured", "trapped", "displaced", "abandoned"};
            String[] places = {"Galle Road, Colombo 04", "Rooftop of Union Place Mall", "Beira Lake Walkway", "Town Hall Park",
                    "Baseline Road, Borella", "Construction site, Havelock Town"};
            List<IncidentRequest> requests = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                requests.add(new IncidentRequest("Sim Reporter " + i, String.format("07712%05d", i), "",
                        types[i % 4], conditions[(i / 2) % 4], places[i % places.length], 1 + i % 4, i % 3 == 0, ""));
            }
            long start = System.nanoTime();
            ConcurrentProcessor.BatchResult batch = processor.processReports(requests);
            System.out.println("  (a) " + batch.getSucceeded().size() + " reports processed on a thread pool, "
                    + batch.getErrors().size() + " failed.");
            Map<String, Integer> scores = processor.calculatePriorities(manager.getAllIncidents());
            System.out.println("  (b) priorities recalculated concurrently for " + scores.size() + " incidents.");
            Map<String, List<MatchEvaluation>> matches = processor.searchTeamsForPending();
            int withTeam = 0;
            for (List<MatchEvaluation> m : matches.values()) {
                if (!m.isEmpty()) {
                    withTeam++;
                }
            }
            System.out.println("  (c) team search ran for " + matches.size() + " pending incidents; "
                    + withTeam + " have at least one suitable team.");
            manager.saveIncidents();
            System.out.printf("  Done in %.1f ms.%n", (System.nanoTime() - start) / 1_000_000.0);
        }



        private void printIncidentTable(List<RescueIncident> list) {
            if (list.isEmpty()) {
                System.out.println("  No incidents recorded.");
                return;
            }
            System.out.printf("%-9s %-24s %-9s %-30s %-6s %-18s%n", "ID", "Animal", "Priority", "Location", "Team", "Status");
            for (RescueIncident i : list) {
                String loc = i.getLocation().length() > 29 ? i.getLocation().substring(0, 28) + "~" : i.getLocation();
                System.out.printf("%-9s %-24s %-9s %-30s %-6s %-18s%n", i.getIncidentID(),
                        i.getAnimal().describe() + " x" + i.getNumberOfAnimals(),
                        i.isAssessed() ? i.getPriorityCategory().getLabel() : "-", loc,
                        i.getAssignedTeam() == null ? "-" : i.getAssignedTeam().getTeamID(), i.getStatus().getLabel());
            }
        }

        private String prompt(String message) {
            System.out.print(message + ": ");
            if (!in.hasNextLine()) {
                throw new InputClosedException();
            }
            return in.nextLine().trim();
        }
}
