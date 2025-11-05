package com.cobolparser;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.proleap.cobol.asg.runner.impl.CobolParserRunnerImpl;
import io.proleap.cobol.preprocessor.CobolPreprocessor.CobolSourceFormatEnum;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * CLI utility to process a list of COBOL files or an entire folder 
 * and save the resulting AST for each file.
 */
public class CobolBatchParserCLI {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java -jar cobol-parser-batch-cli.jar <folder-path> [format]");
            System.err.println("Format options: FIXED, TANDEM (default), VARIABLE");
            System.exit(1);
        }
        
        String inputPath = args[0];
        String format = args.length > 1 ? args[1].toUpperCase() : "TANDEM";
        CobolSourceFormatEnum sourceFormat = CobolSourceFormatEnum.valueOf(format);
        File inputFolder = new File(inputPath);

        if (!inputFolder.exists() || !inputFolder.isDirectory()) {
            System.err.println("ERROR: Folder not found or path is not a directory: " + inputPath);
            System.exit(1);
        }
        
        // Initialize output directory and resources
        File outputDir = CobolASTUtils.initializeOutputDirectory();
        CobolParserRunnerImpl runner = new CobolParserRunnerImpl();
        Gson gson = new GsonBuilder().setPrettyPrinting().create();

        // **CRITICAL:** Instance of the original class to access its private/helper methods
        // The methods (like buildAST) in the original CobolParserCLI.java must be static 
        // or accessible (e.g., package-private) for this to work smoothly.
        CobolParserCLI astBuilder = new CobolParserCLI(); 
        
        // Find COBOL files
        System.out.println("Scanning directory: " + inputPath);
        File[] files = inputFolder.listFiles(
            (dir, name) -> name.toLowerCase().endsWith(".cbl") || name.toLowerCase().endsWith(".cob")
        );
        
        List<File> cobolFiles = (files != null) ? Arrays.asList(files) : new ArrayList<>();
            
        if (cobolFiles.isEmpty()) {
            System.err.println("ERROR: No COBOL files (.cbl or .cob) found in the directory: " + inputPath);
            System.exit(1);
        }

        // Process files
        for (File cobolFile : cobolFiles) {
            CobolASTUtils.processAndSaveFile(cobolFile, sourceFormat, runner, gson, outputDir, astBuilder);
        }

        System.out.println("\n--- Batch Processing Complete ---");
        System.out.println(cobolFiles.size() + " files processed. AST JSON files saved in the '" + outputDir.getName() + "' folder.");
    }
}