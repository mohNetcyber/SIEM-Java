package com.siemapp.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class PythonLauncher {

    private static final Logger logger = LoggerFactory.getLogger(PythonLauncher.class);
    private static final String PYTHON = "python";
    
    private Process pythonProcess;
    private ExecutorService executorService;

    @PostConstruct
    public void startScripts() {
        File scriptDir = new File("python-scripts");
        String scriptPath = new File(scriptDir, "main.py").getAbsolutePath();

        executorService = Executors.newSingleThreadExecutor();
        
        executorService.submit(() -> {
            try {
                ProcessBuilder pb = new ProcessBuilder(PYTHON, scriptPath, "--all");
                pb.directory(scriptDir); // Set working directory for proper imports
                pb.redirectErrorStream(true);
                pythonProcess = pb.start();

                logger.info("▶ Python SIEM generator started: {}", scriptPath);

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(pythonProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        logger.info("🐍 PYTHON: {}", line);
                    }
                }

                int exitCode = pythonProcess.waitFor();
                logger.info("Python process exited with code: {}", exitCode);

            } catch (IOException e) {
                logger.error("❌ Failed to launch Python script: {}", scriptPath, e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Python script thread interrupted");
            }
        });

        logger.info("Python SIEM log generator launched.");
    }

    @PreDestroy
    public void stopScripts() {
        logger.info("Shutting down Python scripts...");
        
        if (pythonProcess != null && pythonProcess.isAlive()) {
            pythonProcess.destroy();
            try {
                if (!pythonProcess.waitFor(5, TimeUnit.SECONDS)) {
                    pythonProcess.destroyForcibly();
                    logger.warn("Python process forcibly terminated");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                pythonProcess.destroyForcibly();
            }
        }
        
        if (executorService != null) {
            executorService.shutdownNow();
        }
        
        logger.info("Python scripts stopped.");
    }
}