package utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ExcelUtil {

    /**
     * Write (overwrite) a list of strings into Excel file (.xlsx).
     * This clears the old data.
     */
    public static void writeListToExcel(List<String> data, String filePath, String sheetName) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet(sheetName);

        int rowNum = 0;
        for (String value : data) {
            Row row = sheet.createRow(rowNum++);
            Cell cell = row.createCell(0);
            cell.setCellValue(value);
        }

        // Auto size column
        sheet.autoSizeColumn(0);

        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            workbook.write(fos);
        }
        workbook.close();
    }

    /**
     * Append a list of strings into Excel file (.xlsx).
     * Creates file/sheet if missing.
     */
    public static void appendListToExcel(List<String> data, String filePath, String sheetName) throws IOException {
        Workbook workbook;
        Sheet sheet;

        File file = new File(filePath);
        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                workbook = new XSSFWorkbook(fis);
            }
            sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                sheet = workbook.createSheet(sheetName);
            }
        } else {
            workbook = new XSSFWorkbook();
            sheet = workbook.createSheet(sheetName);
        }

        int lastRowNum = sheet.getLastRowNum();
        int rowNum = (lastRowNum == 0 && sheet.getRow(0) == null) ? 0 : lastRowNum + 1;

        for (String value : data) {
            Row row = sheet.createRow(rowNum++);
            Cell cell = row.createCell(0);
            cell.setCellValue(value);
        }

        sheet.autoSizeColumn(0);

        try (FileOutputStream fos = new FileOutputStream(filePath)) {
            workbook.write(fos);
        }
        workbook.close();
    }

    /**
     * Read a list of strings from Excel file (.xlsx).
     */
    public static List<String> readListFromExcel(String filePath, String sheetName) throws IOException {
        List<String> list = new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet '" + sheetName + "' does not exist in " + filePath);
            }

            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                Cell cell = row.getCell(0);
                if (cell != null) {
                    list.add(cell.getStringCellValue().trim());
                }
            }
        }
        return list;
    }
}
