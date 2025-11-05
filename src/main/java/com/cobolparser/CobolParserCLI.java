package com.cobolparser;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.proleap.cobol.asg.metamodel.CompilationUnit;
import io.proleap.cobol.asg.metamodel.Program;
import io.proleap.cobol.asg.metamodel.ProgramUnit;
import io.proleap.cobol.asg.metamodel.data.DataDivision;
import io.proleap.cobol.asg.metamodel.procedure.ProcedureDivision;
import io.proleap.cobol.asg.runner.impl.CobolParserRunnerImpl;
import io.proleap.cobol.preprocessor.CobolPreprocessor.CobolSourceFormatEnum;

import java.io.File;
import java.lang.reflect.Method;
import java.util.*;

public class CobolParserCLI {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java -jar cobol-parser-cli.jar <cobol-file> [format]");
            System.err.println("Format options: FIXED, TANDEM (default), VARIABLE");
            System.exit(1);
        }
        System.out.println("Main");
        String filePath = args[0];
        String format = args.length > 1 ? args[1].toUpperCase() : "TANDEM";

        try {
            File cobolFile = new File(filePath);
            
            if (!cobolFile.exists()) {
                System.err.println("ERROR: File not found: " + filePath);
                System.exit(1);
            }

            // Parse the COBOL file
            CobolParserRunnerImpl runner = new CobolParserRunnerImpl();
            CobolSourceFormatEnum sourceFormat = CobolSourceFormatEnum.valueOf(format);
            Program program = runner.analyzeFile(cobolFile, sourceFormat);

            if (program == null) {
                System.err.println("ERROR: Failed to parse the COBOL file");
                System.exit(1);
            }

            // Convert to JSON-friendly structure
            Map<String, Object> result = buildAST(program, cobolFile);

            // Output as JSON
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            String json = gson.toJson(result);
            System.out.println("AST :");
            System.out.println(json);

        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /*private static Map<String, Object> buildAST(Program program, File cobolFile) { */
    static Map<String, Object> buildAST(Program program, File cobolFile) {
        Map<String, Object> ast = new LinkedHashMap<>();
        
        ast.put("fileName", cobolFile.getName());
        ast.put("filePath", cobolFile.getAbsolutePath());
        ast.put("fileSize", cobolFile.length());
        ast.put("parseStatus", "SUCCESS");
        
        List<Map<String, Object>> compilationUnits = new ArrayList<>();
        
        for (CompilationUnit cu : program.getCompilationUnits()) {
            Map<String, Object> cuMap = new LinkedHashMap<>();
            cuMap.put("name", cu.getName());
            
            ProgramUnit pu = cu.getProgramUnit();
            if (pu != null) {
                // Get program name from compilation unit or identification division
                String programName = cu.getName();
                if (pu.getIdentificationDivision() != null) {
                    try {
                        // Try to get program ID using reflection since API varies
                        Object idDiv = pu.getIdentificationDivision();
                        Method method = idDiv.getClass().getMethod("getProgramIdParagraph");
                        Object programIdParagraph = method.invoke(idDiv);
                        if (programIdParagraph != null) {
                            Method nameMethod = programIdParagraph.getClass().getMethod("getProgramName");
                            Object programNameObj = nameMethod.invoke(programIdParagraph);
                            if (programNameObj != null) {
                                Method getNameMethod = programNameObj.getClass().getMethod("getName");
                                programName = (String) getNameMethod.invoke(programNameObj);
                            }
                        }
                    } catch (Exception e) {
                        // Use compilation unit name as fallback
                    }
                }
                cuMap.put("programId", programName);
                
                // Identification Division
                Map<String, Object> identDiv = new LinkedHashMap<>();
                identDiv.put("present", pu.getIdentificationDivision() != null);
                identDiv.put("programId", programName);
                cuMap.put("identificationDivision", identDiv);
                
                // Environment Division
                Map<String, Object> envDiv = new LinkedHashMap<>();
                envDiv.put("present", pu.getEnvironmentDivision() != null);
                cuMap.put("environmentDivision", envDiv);
                
                // Data Division
                cuMap.put("dataDivision", extractDataDivision(pu));
                
                // Procedure Division
                cuMap.put("procedureDivision", extractProcedureDivision(pu));
            }
            
            compilationUnits.add(cuMap);
        }
        
        ast.put("compilationUnits", compilationUnits);
        return ast;
    }

    private static Map<String, Object> extractDataDivision(ProgramUnit pu) {
        Map<String, Object> dataDiv = new LinkedHashMap<>();
        
        DataDivision dataDivision = pu.getDataDivision();
        
        if (dataDivision == null) {
            dataDiv.put("present", false);
            return dataDiv;
        }
        
        dataDiv.put("present", true);
        
        // Working Storage Section
        try {
            Object wss = dataDivision.getWorkingStorageSection();
            if (wss != null) {
                Map<String, Object> wssMap = new LinkedHashMap<>();
                wssMap.put("present", true);
                
                List<Map<String, Object>> dataEntries = new ArrayList<>();
                
                // Get data description entries using reflection to handle API changes
                try {
                    Method getEntriesMethod = wss.getClass().getMethod("getDataDescriptionEntries");
                    @SuppressWarnings("unchecked")
                    List<Object> entries = (List<Object>) getEntriesMethod.invoke(wss);
                    
                    for (Object desc : entries) {
                        Map<String, Object> entryMap = new LinkedHashMap<>();
                        
                        // Level number
                        try {
                            Method getLevelMethod = desc.getClass().getMethod("getLevelNumber");
                            Integer levelNum = (Integer) getLevelMethod.invoke(desc);
                            entryMap.put("levelNumber", levelNum != null ? levelNum.toString() : null);
                        } catch (Exception e) {
                            entryMap.put("levelNumber", null);
                        }
                        
                        // Name
                        try {
                            Method getNameMethod = desc.getClass().getMethod("getName");
                            String name = (String) getNameMethod.invoke(desc);
                            entryMap.put("name", name);
                        } catch (Exception e) {
                            entryMap.put("name", null);
                        }
                        
                        // Picture clause - try different methods
                        try {
                            Method pictureMethod = desc.getClass().getMethod("getPicture");
                            Object picture = pictureMethod.invoke(desc);
                            if (picture != null) {
                                Method getPictureStringMethod = picture.getClass().getMethod("getPictureString");
                                String pictureString = (String) getPictureStringMethod.invoke(picture);
                                entryMap.put("picture", pictureString);
                            }
                        } catch (Exception e) {
                            // Picture not available in this API version
                        }
                        
                        // Value clause
                        try {
                            Method valueMethod = desc.getClass().getMethod("getValue");
                            Object value = valueMethod.invoke(desc);
                            entryMap.put("hasValue", value != null);
                        } catch (Exception e) {
                            entryMap.put("hasValue", false);
                        }
                        
                        dataEntries.add(entryMap);
                    }
                    
                    wssMap.put("dataEntries", dataEntries);
                    wssMap.put("totalEntries", dataEntries.size());
                } catch (Exception e) {
                    wssMap.put("error", "Could not extract data entries: " + e.getMessage());
                    wssMap.put("totalEntries", 0);
                }
                
                dataDiv.put("workingStorageSection", wssMap);
            }
        } catch (Exception e) {
            dataDiv.put("workingStorageError", e.getMessage());
        }
        
        // File Section
        try {
            if (dataDivision.getFileSection() != null) {
                Map<String, Object> fileSection = new LinkedHashMap<>();
                fileSection.put("present", true);
                fileSection.put("fileCount", dataDivision.getFileSection().getFileDescriptionEntries().size());
                dataDiv.put("fileSection", fileSection);
            }
        } catch (Exception e) {
            // File section not available
        }
        
        // Linkage Section
        try {
            if (dataDivision.getLinkageSection() != null) {
                Map<String, Object> linkageSection = new LinkedHashMap<>();
                linkageSection.put("present", true);
                dataDiv.put("linkageSection", linkageSection);
            }
        } catch (Exception e) {
            // Linkage section not available
        }
        
        return dataDiv;
    }

    private static Map<String, Object> extractProcedureDivision(ProgramUnit pu) {
        Map<String, Object> procDiv = new LinkedHashMap<>();
        
        ProcedureDivision procDivision = pu.getProcedureDivision();
        
        if (procDivision == null) {
            procDiv.put("present", false);
            return procDiv;
        }
        
        procDiv.put("present", true);
        
        try {
            procDiv.put("paragraphCount", procDivision.getParagraphs().size());
        } catch (Exception e) {
            procDiv.put("paragraphCount", 0);
        }
        
        try {
            procDiv.put("sectionCount", procDivision.getSections().size());
        } catch (Exception e) {
            procDiv.put("sectionCount", 0);
        }
        
        // Statement statistics
        try {
            List<?> statements = procDivision.getStatements();
            if (statements != null) {
                procDiv.put("totalStatements", statements.size());
                
                // Count by type
                Map<String, Integer> statementCounts = new LinkedHashMap<>();
                for (Object stmt : statements) {
                    try {
                        Method getTypeMethod = stmt.getClass().getMethod("getStatementType");
                        Object type = getTypeMethod.invoke(stmt);
                        String typeString = type.toString();
                        statementCounts.put(typeString, statementCounts.getOrDefault(typeString, 0) + 1);
                    } catch (Exception e) {
                        // Skip this statement
                    }
                }
                procDiv.put("statementsByType", statementCounts);
            }
        } catch (Exception e) {
            procDiv.put("statementsError", e.getMessage());
        }
        
        return procDiv;
    }
}