package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomePage {
    private WebDriver driver;
    private WebDriverWait wait;

    // ===== Locators =====
    private By fromInput = By.id("txtStationFrom"); // From field
    // We'll resolve the suggestions list dynamically via aria-controls; fallbacks below
    private By fromDropdownItems = By.cssSelector("ul[id^='ui-id-'] li");
    private By fromMenuCells = By.xpath("//div[@id='divTopMenu']//table//td");

    private By calendarInput = By.cssSelector("#tdDateFromTo input[title='Select Departure date for availability']");
    private By leftBtn = By.cssSelector("#tdDateFromTo a.icon-left-big");
    private By rightBtn = By.cssSelector("#tdDateFromTo a.icon-right-big");
    private By calendarContainer = By.id("divCalender");

    public HomePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void openUrl(String url) {
        driver.get(url);
    }

    // ================= Source Field =================
    public void clickFrom() {
        wait.until(ExpectedConditions.elementToBeClickable(fromInput)).click();
    }

    public void clearFrom() {
        driver.findElement(fromInput).clear();
    }

    public void typeFrom(String text) {
        driver.findElement(fromInput).sendKeys(text);
    }

    public List<String> getFromDropdownList() {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(fromInput));
        // ensure dropdown opens
        ((JavascriptExecutor) driver).executeScript("arguments[0].dispatchEvent(new Event('input',{bubbles:true}));", input);
        String listId = input.getAttribute("aria-controls");
        if (listId != null && !listId.isEmpty()) {
            By listLocator = By.id(listId);
            wait.until(ExpectedConditions.visibilityOfElementLocated(listLocator));
            By itemsLocator = By.cssSelector("#" + listId + " li, #" + listId + " li div");
            List<WebElement> items = wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(itemsLocator));
            List<String> stations = new ArrayList<>();
            for (WebElement e : items) {
                String t = e.getText();
                if (t != null && !t.trim().isEmpty()) stations.add(t.trim());
            }
            if (!stations.isEmpty()) return stations;
        }
        // fallback to table-based dropdown
        List<WebElement> cells = wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(fromMenuCells));
        List<String> stations = new ArrayList<>();
        for (WebElement c : cells) {
            String t = c.getText();
            if (t != null && !t.trim().isEmpty()) stations.add(t.trim());
        }
        return stations;
    }

    public String selectFromDropdownByIndex(int index) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(fromInput));
        String listId = input.getAttribute("aria-controls");
        By itemsLocator;
        if (listId != null && !listId.isEmpty()) {
            itemsLocator = By.cssSelector("#" + listId + " li, #" + listId + " li div");
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(listId)));
        } else {
            // fallback to table cells
            itemsLocator = fromMenuCells;
        }
        List<WebElement> rawItems = wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(itemsLocator));
        List<WebElement> stationItems = new ArrayList<>();
        for (WebElement el : rawItems) {
            try {
                String t = el.getText();
                if (t == null) continue;
                t = t.trim();
                if (t.isEmpty()) continue;
                // skip menu labels like "To"
                if (t.equalsIgnoreCase("To")) continue;
                // keep entries that look like a station (contain a 2-5 letter code)
                if (t.matches(".*\\b[A-Z]{2,5}\\b.*")) {
                    stationItems.add(el);
                }
            } catch (StaleElementReferenceException ignored) {}
        }
        if (index <= stationItems.size()) {
            WebElement element = stationItems.get(index - 1);
            String selected = element.getText().trim();
            try {
                element.click();
            } catch (Exception e) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
            }
            return selected;
        }
        // Fallback: use keyboard navigation relative to the focused input
        for (int i = 1; i < index; i++) {
            input.sendKeys(Keys.ARROW_DOWN);
            try { Thread.sleep(120); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
        input.sendKeys(Keys.ENTER);
        String selectedViaKeyboard = input.getAttribute("value");
        if (selectedViaKeyboard != null && !selectedViaKeyboard.trim().isEmpty()) {
            return selectedViaKeyboard.trim();
        }
        throw new org.openqa.selenium.NoSuchElementException("Could not select index " + index + " from suggestions");
    }

    // ================= Calendar =================
    public void setJourneyDateDaysAhead(int daysAhead) {
        LocalDate target = LocalDate.now().plusDays(daysAhead);
        DateTimeFormatter displayFmt = DateTimeFormatter.ofPattern("dd-MMM-yy EEE", Locale.ENGLISH);
        String targetDisplay = target.format(displayFmt); // e.g., 04-Oct-25 Sat

        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(calendarInput));
        btn.click();
        try { wait.until(ExpectedConditions.visibilityOfElementLocated(calendarContainer)); } catch (Exception ignored) {}

        String previous = btn.getAttribute("value");
        LocalDate current = null;
        try { if (previous != null && !previous.isEmpty()) current = LocalDate.parse(previous, displayFmt); } catch (Exception ignored) {}

        // Strategy 1: step using arrows by day difference
        if (current != null) {
            long diff = java.time.temporal.ChronoUnit.DAYS.between(current, target);
            By stepBtn = diff > 0 ? rightBtn : leftBtn;
            long steps = Math.abs(diff);
            for (int i = 0; i < steps; i++) {
                String before = btn.getAttribute("value");
                driver.findElement(stepBtn).click();
                // wait until value changes
                new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(d -> {
                            try { return !btn.getAttribute("value").equals(before); } catch (StaleElementReferenceException e) { return true; }
                        });
            }
        }

        // Strategy 2: call site functions directly with epoch millis
        if (!targetDisplay.equals(btn.getAttribute("value"))) {
            long millis = target.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            JavascriptExecutor js = (JavascriptExecutor) driver;
            try { js.executeScript("return DoDateSelect(arguments[0]);", millis); } catch (Exception ignored) {}
            try { js.executeScript("return ShowCalendarFull(arguments[0], window.STrain, 1);", millis); } catch (Exception ignored) {}
        }

        // Strategy 3: direct set and change event
        if (!targetDisplay.equals(btn.getAttribute("value"))) {
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",
                    btn, targetDisplay);
        }

        // Final verification
        new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(ExpectedConditions.attributeToBe(calendarInput, "value", targetDisplay));
    }

    // Opens the calendar popup and keeps it visible briefly for user validation
    public void openCalendarPopup() {
        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(calendarInput));
        btn.click();
        try { wait.until(ExpectedConditions.visibilityOfElementLocated(calendarContainer)); } catch (Exception ignored) {}
        try { Thread.sleep(1500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
