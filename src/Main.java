public class Main {
    public static void main(String[] args) {
        String dataDir = args.length > 0 ? args[0] : "data";
        AppLogger.configure("logs");
        AppLogger.get().info("Application starting with data directory " + dataDir);

        FileManager fileManager = new FileManager(dataDir, "reports");
        IncidentManager manager = new IncidentManager(fileManager, new PriorityCalculator(), new TeamMatcher());
        try {
            manager.loadData();
        } catch (FileOperationException e) {
            System.out.println("WARNING: could not load data - " + e.getMessage());
            System.out.println("The system will start empty. Register teams from the menu (option 4).");
            AppLogger.get().severe("Start-up load failed: " + e.getMessage());
        }
        RescueCoordinator coordinator = new RescueCoordinator("COORD-01", "Rescue Coordinator", "0112345678",
                "coordinator@example", manager);
        ConcurrentProcessor processor = new ConcurrentProcessor(manager, 4);
        new ConsoleUI(manager, coordinator, processor).run();
        AppLogger.get().info("Application finished");
    }
}

