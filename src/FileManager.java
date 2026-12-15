
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


    public class FileManager {
        static  List<String> TEAM_HEADER = Arrays.asList("teamId", "teamName", "members", "animalCategories",
                "rescueSkills", "equipment", "status", "maxSimultaneousIncidents");
        static  List<String> INCIDENT_HEADER = Arrays.asList("incidentId", "animalType", "condition", "location",
                "numberOfAnimals", "immediateDanger", "specialRequirements", "reporterName", "reporterPhone",
                "reporterEmail", "priorityScore", "priorityCategory", "status", "assignedTeamId", "reportedAt");

        private  Path incidentFile;
        private  Path teamFile;
        private  Path reportDirectory;
        private  Object lock = new Object();

        public FileManager(String dataDirectory, String reportDirectory) {
            this.incidentFile = Paths.get(dataDirectory, "incidents.csv");
            this.teamFile = Paths.get(dataDirectory, "teams.csv");
            this.reportDirectory = Paths.get(reportDirectory);
        }

        public Path getIncidentFile() {
            return incidentFile;
        }

        public Path getTeamFile() {
            return teamFile;
        }

        // loading

        public LoadResult<RescueTeam> loadTeams() throws FileOperationException {
            LoadResult<RescueTeam> result = new LoadResult<>();
            if (Files.notExists(teamFile)) {
                throw new FileOperationException("Team file not found: " + teamFile);
            }
            List<String> lines = readLines(teamFile);
            checkHeader(lines, TEAM_HEADER, teamFile);
            Set<String> seen = new HashSet<>();
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> f = CsvUtil.parseLine(line);
                    requireFieldCount(f, TEAM_HEADER.size());
                    RescueTeam team = parseTeam(f);
                    if (!seen.add(team.getTeamId())) {
                        throw new InvalidTeamException("Duplicate team ID " + team.getTeamId());
                    }
                    result.addItem(team);
                } catch (RescueException | RuntimeException e) {
                    reject(result, teamFile, i + 1, e);
                }
            }
            AppLogger.get().info("Loaded " + result.getItems().size() + " teams from " + teamFile
                    + " (" + result.getErrors().size() + " rejected)");
            return result;
        }


        public LoadResult<RescueIncident> loadIncidents(Map<String, RescueTeam> teams) throws FileOperationException {
            LoadResult<RescueIncident> result = new LoadResult<>();
            if (Files.notExists(incidentFile)) {
                AppLogger.get().info("Incident file " + incidentFile + " does not exist yet; starting empty.");
                return result;
            }
            List<String> lines = readLines(incidentFile);
            checkHeader(lines, INCIDENT_HEADER, incidentFile);
            Set<String> seen = new HashSet<>();
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> f = CsvUtil.parseLine(line);
                    requireFieldCount(f, INCIDENT_HEADER.size());
                    RescueIncident incident = parseIncident(f, teams);
                    if (!seen.add(incident.getIncidentID())) {
                        throw new DuplicateIncidentException("Duplicate incident ID " + incident.getIncidentID());
                    }
                    result.addItem(incident);
                } catch (RescueException | RuntimeException e) {
                    reject(result, incidentFile, i + 1, e);
                }
            }
            AppLogger.get().info("Loaded " + result.getItems().size() + " incidents from " + incidentFile
                    + " (" + result.getErrors().size() + " rejected)");
            return result;
        }

        private void reject(LoadResult<?> result, Path file, int lineNumber, Exception e) {
            String message = file.getFileName() + " line " + lineNumber + ": " + e.getMessage();
            result.addError(message);
            AppLogger.get().warning("Rejected CSV row - " + message);
        }

        private void requireFieldCount(List<String> fields, int expected) throws InvalidCsvDataException {
            if (fields.size() != expected) {
                throw new InvalidCsvDataException("Expected " + expected + " fields but found " + fields.size());
            }
        }

        private void checkHeader(List<String> lines, List<String> expected, Path file) throws FileOperationException {
            if (lines.isEmpty()) {
                throw new FileOperationException("File " + file + " is empty (header row missing).");
            }
            try {
                List<String> actual = CsvUtil.parseLine(lines.get(0));
                if (actual.size() != expected.size()) {
                    throw new FileOperationException("File " + file + " has an invalid header row.");
                }
                for (int i = 0; i < expected.size(); i++) {
                    if (!expected.get(i).equalsIgnoreCase(actual.get(i).trim())) {
                        throw new FileOperationException("File " + file + " has an invalid header: expected column '"
                                + expected.get(i) + "' but found '" + actual.get(i).trim() + "'.");
                    }
                }
            } catch (InvalidCsvDataException e) {
                throw new FileOperationException("File " + file + " has an unreadable header row.", e);
            }
        }

        private RescueTeam parseTeam(List<String> f) throws RescueException {
            String id = Validator.requireNonBlank("Team ID", f.get(0));
            List<String> members = Validator.splitList(f.get(2), ";");
            Set<AnimalType> categories = EnumSet.noneOf(AnimalType.class);
            for (String c : Validator.splitList(f.get(3), ";")) {
                categories.add(AnimalType.fromString(c));
            }
            List<String> skills = Validator.splitList(f.get(4), ";");
            List<Equipment> equipment = new ArrayList<>();
            int n = 1;
            for (String spec : Validator.splitList(f.get(5), ";")) {
                equipment.add(Equipment.fromSpec(id + "-EQ" + n++, spec));
            }
            TeamStatus status = TeamStatus.fromString(f.get(6));
            int max;
            try {
                max = Integer.parseInt(f.get(7).trim());
            } catch (NumberFormatException e) {
                throw new InvalidTeamException("Maximum simultaneous incidents '" + f.get(7).trim() + "' is not a number.");
            }
            return new RescueTeam(id, f.get(1), members, categories, skills, equipment, status, max);
        }

        private RescueIncident parseIncident(List<String> f, Map<String, RescueTeam> teams) throws RescueException {
            String id = Validator.requireNonBlank("Incident ID", f.get(0));
            Animal animal = AnimalCreator.create(f.get(1), AnimalCondition.fromString(f.get(2)));
            String location = Validator.validateLocation(f.get(3));
            int count = Validator.parsePositiveInt("Number of animals", f.get(4));
            boolean danger = Validator.parseYesNo("Immediate danger", f.get(5));
            List<String> requirements = Validator.parseRequirements(f.get(6));
            Validator.validateContact(f.get(7), f.get(8), f.get(9));
            Reporter reporter = new Reporter(f.get(7), f.get(8), f.get(9));
            LocalDateTime reportedAt;
            try {
                reportedAt = LocalDateTime.parse(f.get(14).trim());
            } catch (DateTimeParseException e) {
                throw new InvalidCsvDataException("Invalid date/time '" + f.get(14).trim() + "' (expected yyyy-MM-ddTHH:mm:ss)");
            }
            RescueIncident incident = new RescueIncident(id, animal, count, location, danger, requirements, reporter, reportedAt);

            String scoreText = f.get(10).trim();
            String categoryText = f.get(11).trim();
            if (!scoreText.isEmpty()) {
                int score;
                try {
                    score = Integer.parseInt(scoreText);
                } catch (NumberFormatException e) {
                    throw new InvalidPriorityException("Priority score '" + scoreText + "' is not a number.");
                }
                incident.setPriority(score);
                if (!categoryText.isEmpty() && PriorityCategory.fromString(categoryText) != incident.getPriorityCategory()) {
                    throw new InvalidPriorityException("Priority category " + categoryText + " does not match score " + score
                            + " (expected " + incident.getPriorityCategory() + ").");
                }
            } else if (!categoryText.isEmpty()) {
                throw new InvalidPriorityException("Priority category given without a priority score.");
            }

            IncidentStatus status = IncidentStatus.fromString(f.get(12));
            String teamId = f.get(13).trim();
            if (!teamId.isEmpty()) {
                RescueTeam team = teams.get(teamId);
                if (team == null) {
                    throw new InvalidTeamException("Unknown assigned team ID '" + teamId + "'.");
                }
                incident.setAssignedTeam(team);
            }
            boolean needsTeam = status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS
                    || status == IncidentStatus.COMPLETED;
            if (needsTeam && teamId.isEmpty()) {
                throw new InvalidTeamException("Status " + status.getLabel() + " requires an assigned team.");
            }
            if (!needsTeam && !teamId.isEmpty()) {
                throw new InvalidCsvDataException("A " + status.getLabel() + " incident cannot have an assigned team.");
            }
            if (status != IncidentStatus.PENDING && !incident.isAssessed()) {
                throw new InvalidPriorityException("Status " + status.getLabel() + " requires a priority score.");
            }
            incident.setStatus(status);
            return incident;
        }

        //  saving

        public void saveTeams(Collection<RescueTeam> teams) throws FileOperationException {
            List<RescueTeam> sorted = new ArrayList<>(teams);
            sorted.sort(Comparator.comparing(RescueTeam::getTeamId));
            List<String> lines = new ArrayList<>();
            lines.add(CsvUtil.toLine(TEAM_HEADER));
            for (RescueTeam t : sorted) {
                List<String> equipment = new ArrayList<>();
                for (Equipment e : t.getEquipment()) {
                    equipment.add(e.toSpec());
                }
                List<String> categories = new ArrayList<>();
                for (AnimalType a : t.getAnimalCategories()) {
                    categories.add(a.name());
                }
                TeamStatus manual = t.getStatus() == TeamStatus.UNAVAILABLE ? TeamStatus.UNAVAILABLE : TeamStatus.AVAILABLE;
                lines.add(CsvUtil.toLine(Arrays.asList(t.getTeamID(), t.getTeamName(), String.join(";", t.getMembers()),
                        String.join(";", categories), String.join(";", t.getRescueSkills()), String.join(";", equipment),
                        manual.name(), String.valueOf(t.getMaxSimultaneousIncidents()))));
            }
            writeAtomically(teamFile, lines);
            AppLogger.get().info("Saved " + sorted.size() + " teams to " + teamFile);
        }

        public void saveIncidents(Collection<RescueIncident> incidents) throws FileOperationException {
            List<RescueIncident> sorted = new ArrayList<>(incidents);
            sorted.sort(Comparator.comparing(RescueIncident::getIncidentID));
            List<String> lines = new ArrayList<>();
            lines.add(CsvUtil.toLine(INCIDENT_HEADER));
            for (RescueIncident i : sorted) {
                lines.add(CsvUtil.toLine(Arrays.asList(i.getIncidentID(), i.getAnimal().getAnimalType().name(),
                        i.getAnimal().getCondition().name(), i.getLocation(), String.valueOf(i.getNumberOfAnimals()),
                        i.isImmediateDanger() ? "yes" : "no", i.getSpecialRequirementsText(), i.getReporter().getName(),
                        i.getReporter().getPhone(), i.getReporter().getEmail(),
                        i.isAssessed() ? String.valueOf(i.getPriorityScore()) : "",
                        i.isAssessed() ? i.getPriorityCategory().name() : "", i.getStatus().name(),
                        i.getAssignedTeam() == null ? "" : i.getAssignedTeam().getTeamId(),
                        i.getReportedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))));
            }
            writeAtomically(incidentFile, lines);
            AppLogger.get().info("Saved " + sorted.size() + " incidents to " + incidentFile);
        }

        public String saveReport(String reportText) throws FileOperationException {
            Path target = reportDirectory.resolve("rescue_report_"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt");
            writeAtomically(target, Arrays.asList(reportText.split("\n", -1)));
            AppLogger.get().info("Report written to " + target);
            return target.toString();
        }

        // low level

        private List<String> readLines(Path path) throws FileOperationException {
            synchronized (lock) {
                List<String> lines = new ArrayList<>();
                File file = path.toFile();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        lines.add(line);
                    }
                } catch (IOException e) {
                    AppLogger.get().severe("Cannot read " + path + ": " + e.getMessage());
                    throw new FileOperationException("Cannot read file " + path + ": " + e.getMessage(), e);
                }
                return lines;
            }
        }

        private void writeAtomically(Path target, List<String> lines) throws FileOperationException {
            synchronized (lock) {
                try {
                    Path absolute = target.toAbsolutePath();
                    Files.createDirectories(absolute.getParent());
                    Path temp = absolute.resolveSibling(absolute.getFileName() + ".tmp");
                    try (BufferedWriter writer = new BufferedWriter(
                            new OutputStreamWriter(new FileOutputStream(temp.toFile()), StandardCharsets.UTF_8))) {
                        for (String line : lines) {
                            writer.write(line);
                            writer.newLine();
                        }
                    }
                    try {
                        Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                    } catch (AtomicMoveNotSupportedException e) {
                        Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    AppLogger.get().severe("Cannot write " + target + ": " + e.getMessage());
                    throw new FileOperationException("Cannot write file " + target + ": " + e.getMessage(), e);
                }
            }
        }
    }


