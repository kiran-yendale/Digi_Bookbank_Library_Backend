
package com.jspm.ResponseDTO;

import java.util.List;

public class ExcelImportResponseDTO {

    private int totalRecords;
    private int importedRecords;
    private int skippedRecords;
    private List<String> errors;
    private String message;

    public ExcelImportResponseDTO() {
    }

    public ExcelImportResponseDTO(
            int totalRecords,
            int importedRecords,
            int skippedRecords,
            List<String> errors,
            String message) {

        this.totalRecords = totalRecords;
        this.importedRecords = importedRecords;
        this.skippedRecords = skippedRecords;
        this.errors = errors;
        this.message = message;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(int totalRecords) {
        this.totalRecords = totalRecords;
    }

    public int getImportedRecords() {
        return importedRecords;
    }

    public void setImportedRecords(int importedRecords) {
        this.importedRecords = importedRecords;
    }

    public int getSkippedRecords() {
        return skippedRecords;
    }

    public void setSkippedRecords(int skippedRecords) {
        this.skippedRecords = skippedRecords;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
