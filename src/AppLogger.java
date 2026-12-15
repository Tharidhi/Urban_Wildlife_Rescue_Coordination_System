
import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class AppLogger {

    private static Logger LOGGER = Logger.getLogger("WildlifeRescue");
    private static boolean configured = false;

    private AppLogger() {
    }

    public static synchronized Logger get() {
        if (!configured) {
            configure("logs");
        }
        return LOGGER;
    }

    public static synchronized void configure(String logDirectory) {
        configured = true;
        LOGGER.setUseParentHandlers(false);
        for (Handler h : LOGGER.getHandlers()) {
            LOGGER.removeHandler(h);
            h.close();
        }
        LOGGER.setLevel(Level.ALL);
        try {
            File dir = new File(logDirectory);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("Cannot create log directory " + dir);
            }
            FileHandler handler = new FileHandler(new File(dir, "application.log").getPath(), true);
            handler.setEncoding("UTF-8");
            handler.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord r) {
                    return String.format("%1$tF %1$tT.%1$tL [%2$s] [%3$s] %4$s%n",
                            new Date(r.getMillis()), r.getLevel(),
                            Thread.currentThread().getName(), formatMessage(r));
                }
            });
            LOGGER.addHandler(handler);
        } catch (IOException | SecurityException e) {
            System.err.println("Logging to file disabled: " + e.getMessage());
        }
    }
}
