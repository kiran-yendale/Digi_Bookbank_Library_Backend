
package com.jspm.Util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.web.multipart.MultipartFile;

import com.jspm.RequestDTO.StudentRequestDTO;

public class ExcelHelper {

    private ExcelHelper() {
    }

    public static List<StudentRequestDTO> excelToStudents(
            MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Uploaded file is empty.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null || !filename.contains(".")) {
            throw new IllegalArgumentException(
                    "Invalid file name.");
        }

        String extension = filename.substring(
                filename.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        switch (extension) {
            case "xlsx":
            case "xls":
                return readExcel(file.getInputStream());

            case "csv":
                return readCSV(file.getInputStream());

            default:
                throw new IllegalArgumentException(
                        "Only XLSX, XLS and CSV files are supported.");
        }
    }

    private static List<StudentRequestDTO> readExcel(
            InputStream inputStream) throws IOException {

        List<StudentRequestDTO> students = new ArrayList<>();

        try (Workbook workbook =
                     WorkbookFactory.create(inputStream)) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException(
                        "No sheet found in Excel file.");
            }

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());

            if (headerRow == null) {
                throw new IllegalArgumentException(
                        "Excel header row is missing.");
            }

            DataFormatter formatter = new DataFormatter();

            Map<String, Integer> columns =
                    getColumnIndexes(headerRow, formatter);

            validateHeaders(columns);

            for (int i = headerRow.getRowNum() + 1;
                    i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null || isEmptyRow(row, formatter)) {
                    continue;
                }

                StudentRequestDTO dto = new StudentRequestDTO();

                dto.setStudentName(
                        getCellValue(row, columns.get("studentname"),
                                formatter));

                dto.setMobileNumber(
                        getCellValue(row, columns.get("mobilenumber"),
                                formatter));

                dto.setEmail(
                        getCellValue(row, columns.get("email"),
                                formatter));

                dto.setDepartment(
                        getCellValue(row, columns.get("department"),
                                formatter));

                dto.setStudentClass(
                        getCellValue(row, columns.get("studentclass"),
                                formatter));

                students.add(dto);
            }
        }

        return students;
    }

    private static List<StudentRequestDTO> readCSV(
            InputStream inputStream) throws IOException {

        List<StudentRequestDTO> students = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        inputStream, StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();

            if (headerLine == null || headerLine.isBlank()) {
                throw new IllegalArgumentException(
                        "CSV file is empty.");
            }

            String[] headers = parseCSVLine(headerLine);
            Map<String, Integer> columns = new HashMap<>();

            for (int i = 0; i < headers.length; i++) {
                columns.put(normalizeHeader(headers[i]), i);
            }

            validateHeaders(columns);

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] values = parseCSVLine(line);

                StudentRequestDTO dto = new StudentRequestDTO();

                dto.setStudentName(
                        getCSVValue(values, columns.get("studentname")));

                dto.setMobileNumber(
                        getCSVValue(values, columns.get("mobilenumber")));

                dto.setEmail(
                        getCSVValue(values, columns.get("email")));

                dto.setDepartment(
                        getCSVValue(values, columns.get("department")));

                dto.setStudentClass(
                        getCSVValue(values, columns.get("studentclass")));

                students.add(dto);
            }
        }

        return students;
    }

    private static Map<String, Integer> getColumnIndexes(
            Row headerRow,
            DataFormatter formatter) {

        Map<String, Integer> columns = new HashMap<>();

        for (Cell cell : headerRow) {
            String header = normalizeHeader(
                    formatter.formatCellValue(cell));

            columns.put(header, cell.getColumnIndex());
        }

        return columns;
    }

    private static void validateHeaders(
            Map<String, Integer> columns) {

        if (!columns.containsKey("studentname")
                || !columns.containsKey("mobilenumber")) {

            throw new IllegalArgumentException(
                    "Required columns: Student Name and Mobile Number.");
        }
    }

    private static String normalizeHeader(String header) {

        if (header == null) {
            return "";
        }

        String normalized = header
                .replace("\uFEFF", "")
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\s_-]+", "");

        switch (normalized) {

            case "name":
            case "studentfullname":
                return "studentname";

            case "mobile":
            case "phone":
            case "phonenumber":
            case "mobileno":
            case "contactnumber":
            case "contactno":
                return "mobilenumber";

            case "class":
            case "standard":
                return "studentclass";

            default:
                return normalized;
        }
    }

    private static String getCellValue(
            Row row,
            Integer columnIndex,
            DataFormatter formatter) {

        if (columnIndex == null) {
            return "";
        }

        Cell cell = row.getCell(
                columnIndex,
                MissingCellPolicy.RETURN_BLANK_AS_NULL);

        if (cell == null) {
            return "";
        }

        return formatter.formatCellValue(cell).trim();
    }

    private static String getCSVValue(
            String[] values,
            Integer columnIndex) {

        if (columnIndex == null || columnIndex >= values.length) {
            return "";
        }

        return values[columnIndex].trim();
    }

    private static boolean isEmptyRow(
            Row row,
            DataFormatter formatter) {

        for (Cell cell : row) {
            if (!formatter.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private static String[] parseCSVLine(String line) {

        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char current = line.charAt(i);

            if (current == '"') {

                if (insideQuotes
                        && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {

                    value.append('"');
                    i++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (current == ',' && !insideQuotes) {

                values.add(value.toString());
                value.setLength(0);

            } else {
                value.append(current);
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "Invalid CSV file: unmatched quotation mark.");
        }

        values.add(value.toString());

        return values.toArray(new String[0]);
    }
}
