package com.cobolparser;

import com.google.gson.Gson;
import io.proleap.cobol.asg.metamodel.Program;
import io.proleap.cobol.asg.runner.impl.CobolParserRunnerImpl;
import io.proleap.cobol.preprocessor.CobolPreprocessor.CobolSourceFormatEnum;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Map;

/**
 * Utility class to handle the core logic of parsing a single COBOL file 
 * and saving the resulting Abstract Syntax Tree (AST) as JSON.
 */
public class CobolASTUtils {

    private static final String OUTPUT_DIR_NAME = "cobol_asts";
    
    /**
     * Creates the output directory if it doesn't exist.
     * @return The File object representing the output directory.
     */
    public static File initializeOutputDirectory() {
        File outputDir = new File(OUTPUT_DIR_NAME);
        if (!outputDir.exists()) {
            outputDir.mkdirs();
            System.out.println("Created output directory: " + OUTPUT_DIR_NAME);
        }
        return outputDir;
    }

    /**
     * Parses a single COBOL file, converts the AST to JSON, and saves it.
     * * @param cobolFile The COBOL file to process.
     * @param format The COBOL source format (FIXED, TANDEM, VARIABLE).
     * @param runner The CobolParserRunnerImpl instance.
     * @param gson The Gson instance for JSON serialization.
     * @param outputDir The directory where the JSON should be saved.
     * @param astBuilder An object containing the necessary AST building logic 
     * (which will be the old CobolParserCLI methods).
     */
    public static void processAndSaveFile(
            File cobolFile, 
            CobolSourceFormatEnum format, 
            CobolParserRunnerImpl runner, 
            Gson gson, 
            File outputDir,
            CobolParserCLI astBuilder) { // Using the existing CLI class to access its helper methods
        
        System.out.print("\nParsing file: " + cobolFile.getName() + "...");
        
        try {
            Program program = runner.analyzeFile(cobolFile, format);

            if (program == null) {
                System.err.println("\n\tERROR: Failed to parse the COBOL file: " + cobolFile.getName());
                return;
            }

            // Reflection is tricky, so we use the existing public/private helper methods 
            // from the original class, assuming they are accessible or can be modified 
            // to be accessible (e.g., package-private).
            // For this example, we'll assume the helper methods in CobolParserCLI are static and accessible.
            @SuppressWarnings("unchecked")
            Map<String, Object> result = astBuilder.buildAST(program, cobolFile);
            String json = gson.toJson(result);
            
            // Save the JSON to a document
            String outputFileName = cobolFile.getName().replace('.', '_') + "_ast.json";
            File outputFile = new File(outputDir, outputFileName);
            saveJsonToFile(json, outputFile);

            System.out.println(" SUCCESS. AST saved to: " + outputFile.getName());

        } catch (Exception e) {
            System.err.println("\n\tERROR processing " + cobolFile.getName() + ": " + e.getMessage());
        }
    }

    /**
     * Saves the JSON string to a specified file.
     */
    private static void saveJsonToFile(String json, File outputFile) throws IOException {
        try (FileWriter writer = new FileWriter(outputFile)) {
            writer.write(json);
        }
    }
}