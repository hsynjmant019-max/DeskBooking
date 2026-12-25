package com.mycompany.deskbooking.util;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

// Gives one Logger for the whole program.
// Messages are shown on the console and also saved in the file "booking.log"
public class AppLogger {

    private static Logger logger = null;

    public static synchronized Logger getLogger() {
        if (logger == null) {
            // One line for each message: 2026-12-20 09:15:00 INFO message
            System.setProperty("java.util.logging.SimpleFormatter.format",
                    "%1$tF %1$tT %4$s %5$s%6$s%n");
            logger = Logger.getLogger("DeskBooking");
            try {
                // true = add to the end of the old file, do not delete it
                FileHandler fileHandler = new FileHandler("booking.log", true);
                fileHandler.setEncoding("UTF-8");
                fileHandler.setFormatter(new SimpleFormatter());
                logger.addHandler(fileHandler);
            } catch (IOException e) {
                System.out.println("Can not create log file: " + e.getMessage());
            }
        }
        return logger;
    }
}
