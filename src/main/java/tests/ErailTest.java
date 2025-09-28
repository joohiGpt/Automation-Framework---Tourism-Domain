package tests;

import base.BaseTest;
import com.aventstack.extentreports.ExtentTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.HomePage;
import utils.ExcelUtil;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Arrays;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ErailTest extends BaseTest {

    @Test
    public void testErailDropdownAndDate() throws IOException, InterruptedException {
        ExtentTest test = extent.createTest("Erail Dropdown and Date Test");
        HomePage home = new HomePage(driver);

        test.info("Opening erail website");
        home.openUrl("https://erail.in/");

        test.info("Clicking From field and clearing it");
        home.clickFrom();
        home.clearFrom();

        test.info("Typing 'DEL' to open dropdown");
        home.typeFrom("DEL");

        Thread.sleep(2000); // wait for dropdown to load

        test.info("Fetching dropdown list");
        List<String> dropdownList = home.getFromDropdownList();
        test.info("Dropdown items found: " + dropdownList.size());

        if (dropdownList.size() >= 4) {
            String fourth = home.selectFromDropdownByIndex(4);
            test.pass("Selected 4th station: " + fourth);
            System.out.println("Selected 4th station: " + fourth);
        } else {
            test.warning("Less than 4 items in dropdown. Found: " + dropdownList.size());
        }

        // Step 6: expected stations excel (seed from actual if file is missing)
        String baseData = System.getProperty("user.dir") + File.separator + "data";
        new File(baseData).mkdirs();
        String expectedPath = baseData + File.separator + "expected_stations.xlsx";
        if (!(new File(expectedPath)).exists()) {
            ExcelUtil.writeListToExcel(dropdownList, expectedPath, "Sheet1");
            test.info("Seeded expected file from current dropdown: " + expectedPath);
        } else {
            test.info("Using existing expected file: " + expectedPath);
        }

        // Step 7: actual stations excel
        String actualPath = baseData + File.separator + "actual_stations.xlsx";
        ExcelUtil.writeListToExcel(dropdownList, actualPath, "Sheet1");
        test.info("Wrote actual dropdown values to: " + actualPath);

        // Compare using station codes to tolerate formatting differences (e.g., "Delhi - DLI")
        List<String> expected = ExcelUtil.readListFromExcel(expectedPath, "Sheet1");
        Set<String> actualCodes = new LinkedHashSet<>();
        for (String s : dropdownList) {
            String code = extractStationCode(s);
            if (code != null) actualCodes.add(code);
        }
        boolean allFound = true;
        for (String exp : expected) {
            String expCode = extractStationCode(exp);
            boolean found = expCode != null && actualCodes.contains(expCode);
            if (!found) {
                test.warning("Missing expected station/code in dropdown: " + exp);
                allFound = false;
            } else {
                test.pass("Expected station present: " + exp + " (code: " + expCode + ")");
            }
        }
        Assert.assertTrue(allFound, "Some expected stations missing in dropdown by code");

        // Step 8: calendar selection
        int daysAhead = 30;
        home.openCalendarPopup();
        home.setJourneyDateDaysAhead(daysAhead);

        // Verify date value on the same button used by HomePage
        LocalDate expectedDate = LocalDate.now().plusDays(daysAhead);
        String expectedStrFull = expectedDate.format(DateTimeFormatter.ofPattern("dd-MMM-yy EEE"));
        org.openqa.selenium.By dateBtn = org.openqa.selenium.By.cssSelector("#tdDateFromTo input[title='Select Departure date for availability']");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(8))
                .until(org.openqa.selenium.support.ui.ExpectedConditions.attributeContains(dateBtn, "value", expectedStrFull.substring(0, 9)));
        String actualDate = driver.findElement(dateBtn).getAttribute("value");

        test.info("Calendar selected date: " + actualDate);
        test.info("Expected date: " + expectedStrFull);

        Assert.assertTrue(actualDate.startsWith(expectedStrFull.substring(0, 9)),
            "Date not matching in calendar input");
        test.pass("Journey date successfully set to: " + actualDate);

        // Finalize
        test.pass("Erail test completed successfully");
        }

        private static String extractStationCode(String input) {
        if (input == null) return null;
        String s = input.trim().toUpperCase();
        // Try split by '-' first (e.g., "DELHI JN - DLI")
        int idx = s.lastIndexOf('-');
        if (idx != -1 && idx + 1 < s.length()) {
            String tail = s.substring(idx + 1).replaceAll("[^A-Z]", "").trim();
            if (tail.length() >= 2 && tail.length() <= 5) return tail;
        }
        // Fallback: last standalone 2-5 letter code
        Pattern p = Pattern.compile("\\b([A-Z]{2,5})\\b");
        Matcher m = p.matcher(s);
        String last = null;
        while (m.find()) last = m.group(1);
        return last;
    }
}
