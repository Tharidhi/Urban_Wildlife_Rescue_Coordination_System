
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TestRunner {

        interface Check {
            void run() throws Exception;
        }

        private static int passed = 0;
        private static  List<String> failures = new ArrayList<>();

        public static void main(String[] args) throws Exception {
            Path logs = Files.createTempDirectory("wrs-logs");
            AppLogger.configure(logs.toString());

            test("CSV escape/parse round trip keeps commas and quotes", () -> {
                List<String> fields = Arrays.asList("a,b", "say \"hi\"", "plain", "");
                check(fields.equals(CsvUtil.parseLine(CsvUtil.toLine(fields))), "round trip differs");
            });
            test("CSV parser rejects an unterminated quote", () -> expect("InvalidCsvDataException", () -> CsvUtil.parseLine("a,\"b")));
            test("Validator accepts valid and rejects invalid contact details", () -> {
                Validator.validateContact("Ann", "0771234567", "");
                Validator.validateContact("Ann", "", "ann@example.com");
                expect("InvalidInputException", () -> Validator.validateContact("Ann", "12", ""));
                expect("InvalidInputException", () -> Validator.validateContact("Ann", "", ""));
                expect("InvalidInputException", () -> Validator.validateContact("Ann", "", "not-an-email"));
            });
            test("Animal factory builds subclasses with different risk factors (polymorphism)", () -> {
                Animal bird = AnimalCreator.create("bird", AnimalCondition.INJURED);
                Animal mammal = AnimalCreator.create("MAMMAL", AnimalCondition.TRAPPED);
                check(bird.getAnimalType() == AnimalType.BIRD, "bird type");
                check(bird.getRiskFactor() != mammal.getRiskFactor(), "risk factors should differ");
                check(bird.getRequiredSkills().contains("first aid"), "injured needs first aid");
                check(mammal.getRequiredSkills().contains("technical rescue"), "trapped needs technical rescue");
            });
            test("Invalid animal type is rejected", () -> expectType(InvalidAnimalTypeException.class,
                    () -> AnimalCreator.create("dragon", AnimalCondition.INJURED)));

            PriorityCalculator calc = new PriorityCalculator();
            test("Priority: injured bird in danger on a road is CRITICAL", () -> {
                int s = calc.calculateScore(incident(AnimalType.BIRD, AnimalCondition.INJURED, "Galle Road", 1, true));
                check(s == 84, "expected 84 but was " + s);
                check(calc.assignCategory(s) == PriorityCategory.CRITICAL, "category");
            });
            test("Priority: displaced reptile in a park is LOW", () -> {
                int s = calc.calculateScore(incident(AnimalType.REPTILE, AnimalCondition.DISPLACED, "Town Park", 1, false));
                check(calc.assignCategory(s) == PriorityCategory.LOW, "expected LOW, score " + s);
            });
            test("Priority score is capped at 100 and categories follow the thresholds", () -> {
                int s = calc.calculateScore(incident(AnimalType.MAMMAL, AnimalCondition.INJURED, "Highway", 50, true));
                check(s == 100, "cap expected 100 but was " + s);
                check(PriorityCategory.fromScore(55) == PriorityCategory.HIGH, "55 -> HIGH");
                check(PriorityCategory.fromScore(35) == PriorityCategory.MEDIUM, "35 -> MEDIUM");
                expectType(InvalidPriorityException.class, () -> PriorityCategory.fromScore(101));
            });
            test("Priority calculator rejects missing data", () -> {
                expectType(InvalidPriorityException.class, () -> calc.calculateScore(null));
                expectType(InvalidPriorityException.class, () -> calc.calculateScore(incident(AnimalType.BIRD, AnimalCondition.INJURED, " ", 1, true)));
            });

            test("Report incident: unique sequential IDs, priority assigned, saved to CSV", () -> {
                IncidentManager m = newManager();
                RescueIncident a = m.reportIncident(request("bird", "injured", "Galle Road, Colombo", 1, true, "climbing equipment"));
                RescueIncident b = m.reportIncident(request("reptile", "displaced", "Town Hall Park", 1, false, ""));
                check(a.getIncidentID().equals("INC-0001") && b.getIncidentID().equals("INC-0002"), "ids " + a.getIncidentID() + "," + b.getIncidentID());
                check(a.getPriorityCategory() == PriorityCategory.CRITICAL, "a critical");
                check(Files.readAllLines(csvDir(m).resolve("incidents.csv")).size() == 3, "header + 2 rows");
            });
            test("Report incident: invalid inputs raise the right exceptions", () -> {
                IncidentManager m = newManager();
                expectType(InvalidAnimalTypeException.class, () -> m.reportIncident(request("dragon", "injured", "Galle Road", 1, true, "")));
                expectType(MissingLocationException.class, () -> m.reportIncident(request("bird", "injured", "", 1, true, "")));
                expectType(InvalidInputException.class, () -> m.reportIncident(request("bird", "hurt", "Galle Road", 1, true, "")));
                expectType(InvalidInputException.class, () -> m.reportIncident(request("bird", "injured", "Galle Road", 0, true, "")));
                expectType(InvalidInputException.class, () -> m.reportIncident(new IncidentRequest("Bob", "", "", "bird", "injured", "Galle Road", 1, true, "")));
                check(m.getAllIncidents().isEmpty(), "failed reports must not be stored");
            });
            test("Team search: only the team with skills, equipment and availability is suitable", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "injured", "Galle Road, Colombo", 1, true, "climbing equipment"));
                List<MatchEvaluation> matches = m.searchSuitableTeams(i.getIncidentID());
                check(matches.size() == 1 && matches.get(0).getTeam().getTeamID().equals("T001"), "expected only T001, got " + matches.size());
                check(i.getStatus() == IncidentStatus.PENDING, "status stays pending");
            });
            test("No suitable team -> incident stays to Pending ", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("mammal", "injured", "Kandy Road", 2, true, "ladder"));
                check(m.searchSuitableTeams(i.getIncidentID()).isEmpty(), "no team expected");
                check(i.getStatus() == IncidentStatus.PENDING, "status " + i.getStatus());
            });
            test("Full flow: assign -> in progress -> completed releases the team", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "injured", "Galle Road, Colombo", 1, true, "climbing equipment"));
                m.assignTeam(i.getIncidentID(), "T001");
                RescueTeam t = m.getTeam("T001");
                check(i.getStatus() == IncidentStatus.ASSIGNED && t.getCurrentIncidents() == 1 && t.getStatus() == TeamStatus.ASSIGNED, "after assign");
                m.updateStatus(i.getIncidentID(), "in progress");
                m.updateStatus(i.getIncidentID(), "completed");
                check(i.getStatus() == IncidentStatus.COMPLETED && t.getCurrentIncidents() == 0 && t.getStatus() == TeamStatus.AVAILABLE, "after completion");
            });
            test("Assigning an unavailable team is rejected", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "displaced", "Town Hall Park", 1, false, ""));
                expectType(TeamUnavailableException.class, () -> m.assignTeam(i.getIncidentID(), "T005"));
            });
            test("Assigning a team without the required equipment is rejected", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "displaced", "Town Hall Park", 1, false, "climbing equipment"));
                expectType(MissingEquipmentException.class, () -> m.assignTeam(i.getIncidentID(), "T004"));
                check(i.getStatus() == IncidentStatus.PENDING, "must remain pending");
            });
            test("Assigning a team that lacks skills or the animal category is rejected", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("reptile", "displaced", "Town Hall Park", 1, false, ""));
                expectType(InvalidTeamException.class, () -> m.assignTeam(i.getIncidentID(), "T001"));
            });
            test("Workload limit: a team cannot exceed its maximum simultaneous incidents", () -> {
                IncidentManager m = newManager();
                RescueIncident a = m.reportIncident(request("reptile", "displaced", "Town Hall Park", 1, false, ""));
                RescueIncident b = m.reportIncident(request("reptile", "displaced", "Town Hall Park", 1, false, ""));
                m.assignTeam(a.getIncidentID(), "T002");
                m.assignTeam(b.getIncidentID(), "T002");
                RescueIncident c = m.reportIncident(request("reptile", "displaced", "Town Hall Park", 1, false, ""));
                expectType(TeamUnavailableException.class, () -> m.assignTeam(c.getIncidentID(), "T002"));
            });
            test("Invalid status transitions and unknown IDs are rejected", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "displaced", "Town Hall Park", 1, false, ""));
                expectType(InvalidInputException.class, () -> m.updateStatus(i.getIncidentID(), "completed"));
                expectType(InvalidInputException.class, () -> m.updateStatus(i.getIncidentID(), "flying"));
                expectType(IncidentNotFoundException.class, () -> m.getIncident("INC-9999"));
            });
            test("Duplicate team ID is rejected", () -> {
                IncidentManager m = newManager();
                expectType(InvalidTeamException.class, () -> m.registerTeam(team("T001", EnumSet.of(AnimalType.BIRD), "bird handling", "", 1, TeamStatus.AVAILABLE)));
            });
            test("Invalid team data is rejected", () -> {
                expectType(InvalidTeamException.class, () -> team("bad id!", EnumSet.of(AnimalType.BIRD), "bird handling", "", 1, TeamStatus.AVAILABLE));
                expectType(InvalidTeamException.class, () -> team("T9", EnumSet.noneOf(AnimalType.class), "bird handling", "", 1, TeamStatus.AVAILABLE));
                expectType(InvalidTeamException.class, () -> team("T9", EnumSet.of(AnimalType.BIRD), "bird handling", "", 0, TeamStatus.AVAILABLE));
                expectType(InvalidTeamException.class, () -> Equipment.fromSpec("x", "Net|CAPTURE"));
            });
            test("Critical incidents get priority: low priority cannot take the last slot a critical one needs", () -> {
                IncidentManager m = newManager();
                m.registerTeam(team("S01", EnumSet.of(AnimalType.AMPHIBIAN), "amphibian handling;first aid", "", 1, TeamStatus.AVAILABLE));
                m.setTeamAvailability("T002", false);
                m.setTeamAvailability("T004", false);
                RescueIncident low = m.reportIncident(request("amphibian", "displaced", "Town Hall Park", 1, false, ""));
                RescueIncident crit = m.reportIncident(request("amphibian", "injured", "Galle Road", 1, true, ""));
                expectType(PriorityConflictException.class, () -> m.assignTeam(low.getIncidentID(), "S01"));
                m.assignTeam(crit.getIncidentID(), "S01");
            });
            test("Auto-assign works through the queue most urgent first", () -> {
                IncidentManager m = newManager();
                m.registerTeam(team("S01", EnumSet.of(AnimalType.AMPHIBIAN), "amphibian handling;first aid", "", 1, TeamStatus.AVAILABLE));
                m.setTeamAvailability("T002", false);
                m.setTeamAvailability("T004", false);
                RescueIncident low = m.reportIncident(request("amphibian", "displaced", "Town Hall Park", 1, false, ""));
                RescueIncident crit = m.reportIncident(request("amphibian", "injured", "Galle Road", 1, true, ""));
                m.autoAssignPending();
                check(crit.getStatus() == IncidentStatus.ASSIGNED && crit.getAssignedTeam().getTeamID().equals("S01"), "critical assigned first");
                check(low.getStatus() != IncidentStatus.ASSIGNED || !low.getAssignedTeam().getTeamID().equals("S01"), "low must not take S01");
            });
            test("Report contains completed and pending sections", () -> {
                IncidentManager m = newManager();
                m.reportIncident(request("bird", "injured", "Galle Road", 1, true, ""));
                String r = m.buildReport();
                check(r.contains("COMPLETED INCIDENTS") && r.contains("PENDING INCIDENTS") && r.contains("INC-0001"), "report content");
            });

            test("Persistence: data saved by one manager is loaded by another and workloads are rebuilt", () -> {
                IncidentManager m = newManager();
                RescueIncident i = m.reportIncident(request("bird", "injured", "Galle Road, Colombo", 1, true, "climbing equipment"));
                m.assignTeam(i.getIncidentID(), "T001");
                m.updateStatus(i.getIncidentID(), "in progress");
                m.reportIncident(request("mammal", "injured", "Kandy Road", 2, true, "ladder"));
                Path dir = csvDir(m);
                IncidentManager m2 = new IncidentManager(new FileManager(dir.toString(), dir.resolve("reports").toString()), new PriorityCalculator(), new TeamMatcher());
                m2.loadData();
                check(m2.getAllIncidents().size() == 2 && m2.getTeams().size() == 5, "counts");
                check(m2.getIncident("INC-0001").getStatus() == IncidentStatus.IN_PROGRESS, "status kept");
                check(m2.getTeam("T001").getCurrentIncidents() == 1, "workload rebuilt");
                check(m2.getLoadWarnings().isEmpty(), "unexpected warnings " + m2.getLoadWarnings());
                RescueIncident next = m2.reportIncident(request("bird", "displaced", "Town Hall Park", 1, false, ""));
                check(next.getIncidentID().equals("INC-0003"), "ID counter continues: " + next.getIncidentID());
            });
            test("Invalid CSV rows are rejected individually and reported", () -> {
                IncidentManager m = newManager();
                Path dir = csvDir(m);
                String header = String.join(",", FileManager_INCIDENT_HEADER());
                List<String> lines = new ArrayList<>();
                lines.add(header);
                lines.add("INC-0001,BIRD,INJURED,Galle Road,1,yes,,Amal,0771234567,,84,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0002,DRAGON,INJURED,Galle Road,1,yes,,Amal,0771234567,,84,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0003,BIRD,INJURED,,1,yes,,Amal,0771234567,,84,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0004,BIRD,INJURED,Galle Road,1,yes,,Amal,0771234567,,20,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0001,BIRD,INJURED,Galle Road,1,yes,,Amal,0771234567,,84,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0006,BIRD,INJURED,Galle Road,1,yes,,Amal,0771234567,,84,CRITICAL,ASSIGNED,T999,2026-11-28T08:15:00");
                lines.add("INC-0007,BIRD,INJURED,Galle Road,x,yes,,Amal,0771234567,,84,CRITICAL,PENDING,,2026-11-28T08:15:00");
                lines.add("INC-0008,BIRD,INJURED");
                Files.write(dir.resolve("incidents.csv"), lines, StandardCharsets.UTF_8);
                IncidentManager m2 = new IncidentManager(new FileManager(dir.toString(), dir.resolve("reports").toString()), new PriorityCalculator(), new TeamMatcher());
                m2.loadData();
                check(m2.getAllIncidents().size() == 1, "only INC-0001 is valid, got " + m2.getAllIncidents().size());
                check(m2.getLoadWarnings().size() == 7, "7 rejected rows expected, got " + m2.getLoadWarnings().size() + ": " + m2.getLoadWarnings());
            });
            test("File failures: missing team file, bad header and unreadable path raise FileOperationException", () -> {
                Path dir = Files.createTempDirectory("wrs-empty");
                FileManager fm = new FileManager(dir.toString(), dir.resolve("reports").toString());
                expectType(FileOperationException.class, () -> fm.loadTeams());
                check(fm.loadIncidents(new java.util.HashMap<>()).getItems().isEmpty(), "missing incidents file = empty");
                Files.write(dir.resolve("teams.csv"), Arrays.asList("wrong,header"), StandardCharsets.UTF_8);
                expectType(FileOperationException.class, () -> fm.loadTeams());
                Files.delete(dir.resolve("teams.csv"));
                Files.createDirectory(dir.resolve("teams.csv"));
                expectType(FileOperationException.class, () -> fm.loadTeams());
            });
            test("Write failure is reported (target path is a directory)", () -> {
                Path dir = Files.createTempDirectory("wrs-wf");
                Files.createDirectory(dir.resolve("incidents.csv"));
                Files.createFile(dir.resolve("incidents.csv").resolve("keep.txt"));
                FileManager fm = new FileManager(dir.toString(), dir.resolve("reports").toString());
                expectType(FileOperationException.class, () -> fm.saveIncidents(new ArrayList<>()));
            });

            test("Concurrency: 60 simultaneous reports get 60 unique IDs and all are saved", () -> {
                IncidentManager m = newManager();
                ConcurrentProcessor p = new ConcurrentProcessor(m, 8);
                List<IncidentRequest> reqs = new ArrayList<>();
                String[] types = {"bird", "mammal", "reptile", "amphibian"};
                for (int i = 0; i < 60; i++) {
                    reqs.add(new IncidentRequest("Reporter " + i, "07712345" + String.format("%02d", i), "", types[i % 4], "injured", "Galle Road " + i, 1 + i % 5, i % 2 == 0, ""));
                }
                reqs.add(new IncidentRequest("Bad", "0771234567", "", "dragon", "injured", "Galle Road", 1, true, ""));
                ConcurrentProcessor.BatchResult result = p.processReports(reqs);
                check(result.getSucceeded().size() == 60, "succeeded " + result.getSucceeded().size());
                check(result.getErrors().size() == 1, "errors " + result.getErrors().size());
                Set<String> ids = new HashSet<>();
                for (RescueIncident i : result.getSucceeded()) {
                    ids.add(i.getIncidentID());
                }
                check(ids.size() == 60 && m.getAllIncidents().size() == 60, "unique ids " + ids.size());
                check(Files.readAllLines(csvDir(m).resolve("incidents.csv")).size() == 61, "file rows");
                Map<String, Integer> scores = p.calculatePriorities(m.getAllIncidents());
                check(scores.size() == 60, "scores " + scores.size());
                Map<String, List<MatchEvaluation>> found = p.searchTeamsForPending();
                check(found.size() == 60, "pending searched " + found.size());
            });
            test("Concurrency: parallel assignment never exceeds team capacity", () -> {
                IncidentManager m = newManager();
                List<RescueIncident> list = new ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    list.add(m.reportIncident(request("reptile", "displaced", "Town Hall Park " + i, 1, false, ""), false));
                }
                List<Thread> threads = new ArrayList<>();
                final int[] ok = {0};
                for (RescueIncident inc : list) {
                    Thread t = new Thread(() -> {
                        try {
                            m.assignTeam(inc.getIncidentID(), "T002");
                            synchronized (ok) {
                                ok[0]++;
                            }
                        } catch (Exception expected) {
                            // capacity reached
                        }
                    });
                    threads.add(t);
                    t.start();
                }
                for (Thread t : threads) {
                    t.join();
                }
                check(ok[0] == 2 && m.getTeam("T002").getCurrentIncidents() == 2, "assigned " + ok[0]);
            });

            System.out.println();
            System.out.println("Passed: " + passed + "   Failed: " + failures.size());
            for (String f : failures) {
                System.out.println("  FAILED " + f);
            }
            System.exit(failures.isEmpty() ? 0 : 1);
        }



        private static List<String> FileManager_INCIDENT_HEADER() {
            return Arrays.asList("incidentId", "animalType", "condition", "location", "numberOfAnimals", "immediateDanger",
                    "specialRequirements", "reporterName", "reporterPhone", "reporterEmail", "priorityScore",
                    "priorityCategory", "status", "assignedTeamId", "reportedAt");
        }

        private static void test(String name, Check body) {
            try {
                body.run();
                passed++;
                System.out.println("PASS  " + name);
            } catch (Throwable t) {
                failures.add(name + " -> " + t);
                System.out.println("FAIL  " + name + " -> " + t);
            }
        }

        private static void check(boolean condition, String message) {
            if (!condition) {
                throw new AssertionError(message);
            }
        }

        private static void expectType(Class<? extends Exception> type, Check body) throws Exception {
            try {
                body.run();
            } catch (Exception e) {
                if (type.isInstance(e)) {
                    return;
                }
                throw new AssertionError("expected " + type.getSimpleName() + " but got " + e);
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
        }

        private static void expect(String simpleName, Check body) throws Exception {
            try {
                body.run();
            } catch (Exception e) {
                if (e.getClass().getSimpleName().equals(simpleName)) {
                    return;
                }
                throw new AssertionError("expected " + simpleName + " but got " + e);
            }
            throw new AssertionError("expected " + simpleName + " but nothing was thrown");
        }

        private static RescueIncident incident(AnimalType type, AnimalCondition cond, String location, int count, boolean danger) {
            return new RescueIncident("INC-T", AnimalCreator.create(type, cond), count, location, danger, new ArrayList<>(),
                    new Reporter("Tester", "0771234567", ""), null);
        }

        private static IncidentRequest request(String type, String cond, String loc, int count, boolean danger, String req) {
            return new IncidentRequest("Test Reporter", "0771234567", "tester@example.com", type, cond, loc, count, danger, req);
        }

        private static RescueTeam team(String id, Set<AnimalType> cats, String skills, String equipment, int max, TeamStatus status)
                throws Exception {
            List<Equipment> eq = new ArrayList<>();
            int n = 1;
            for (String spec : Validator.splitList(equipment, ";")) {
                eq.add(Equipment.fromSpec(id + "-EQ" + n++, spec));
            }
            return new RescueTeam(id, id + " team", Arrays.asList("Member A"), cats, Validator.splitList(skills, ";"), eq, status, max);
        }

        private static final java.util.Map<IncidentManager, Path> DIRS = new java.util.WeakHashMap<>();

        private static Path csvDir(IncidentManager m) {
            return DIRS.get(m);
        }


        private static IncidentManager newManager() throws Exception {
            Path dir = Files.createTempDirectory("wrs-test");
            FileManager fm = new FileManager(dir.toString(), dir.resolve("reports").toString());
            IncidentManager m = new IncidentManager(fm, new PriorityCalculator(), new TeamMatcher());
            DIRS.put(m, dir);
            EnumSet<AnimalType> all = EnumSet.allOf(AnimalType.class);
            String carrier = "Animal carrier|TRANSPORT|2|bird/mammal/reptile/amphibian";
            m.registerTeam(team("T001", EnumSet.of(AnimalType.BIRD), "bird handling;first aid;technical rescue",
                    "Bird net|CAPTURE|2|bird;" + carrier + ";Climbing kit|CLIMBING|1|bird/mammal", 3, TeamStatus.AVAILABLE));
            m.registerTeam(team("T002", EnumSet.of(AnimalType.REPTILE, AnimalType.AMPHIBIAN), "reptile handling;amphibian handling;first aid",
                    "Snake tongs|CAPTURE|2|reptile;" + carrier, 2, TeamStatus.AVAILABLE));
            m.registerTeam(team("T003", EnumSet.of(AnimalType.MAMMAL), "mammal handling;first aid;technical rescue",
                    "Capture pole|CAPTURE|2|mammal;" + carrier + ";Climbing kit|CLIMBING|2|bird/mammal", 4, TeamStatus.AVAILABLE));
            m.registerTeam(team("T004", all, "bird handling;mammal handling;reptile handling;amphibian handling;first aid",
                    carrier + ";Hand net|CAPTURE|1|bird/amphibian", 2, TeamStatus.AVAILABLE));
            m.registerTeam(team("T005", all, "bird handling;mammal handling;reptile handling;amphibian handling;first aid;technical rescue",
                    carrier + ";Climbing kit|CLIMBING|1|bird/mammal", 2, TeamStatus.UNAVAILABLE));
            return m;
        }



}
