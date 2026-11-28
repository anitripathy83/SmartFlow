package com.smartflow;

import com.smartflow.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point of SmartFlow - Adaptive Traffic Signal Simulator.
 * Without arguments the graphical application starts; see {@link ConsoleApp}
 * for the command-line options.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "--benchmark".equals(args[0])) {
            ConsoleApp.benchmarkAll();
            return;
        }
        if (args.length > 0 && "--selftest".equals(args[0])) {
            System.exit(ConsoleApp.selfTest() == 0 ? 0 : 1);
            return;
        }

        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // fall back to the default look and feel - not a fatal problem
            System.err.println("Nimbus look and feel not available: " + e.getMessage());
        }

        // Swing components must be created on the Event Dispatch Thread
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new MainFrame().setVisible(true);
            }
        });
    }
}
