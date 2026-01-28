import greenfoot.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Overlay for showing tutorial instructions.
 * 
 * @author Adam Fung
 */
public class TutorialOverlay extends Actor {
    private static final int MAX_WIDTH = 760;
    private static final int PADDING = 18;
    private static final int LINE_GAP = 6;
    private static final int BORDER_THICKNESS = 2;
    private static final Color TEXT_COLOR = new Color(240, 240, 240);
    private static final Color BACKGROUND_COLOR = new Color(10, 12, 18, 210);
    private static final Color BORDER_COLOR = new Color(120, 150, 200, 200);

    private String message = "";
    private boolean showContinue = false;

    public void setMessage(String message, boolean showContinue) {
        this.message = message == null ? "" : message;
        this.showContinue = showContinue;
        refreshImage();
    }

    private void refreshImage() {
        List<GreenfootImage> lines = new ArrayList<>();
        int width = 0;
        int height = 0;

        for (String line : wrapText(message, MAX_WIDTH - (PADDING * 2))) {
            GreenfootImage lineImage = new GreenfootImage(line, 16, TEXT_COLOR, new Color(0, 0, 0, 0));
            lines.add(lineImage);
            width = Math.max(width, lineImage.getWidth());
            height += lineImage.getHeight() + LINE_GAP;
        }

        if (showContinue) {
            GreenfootImage hint = new GreenfootImage("Click to continue", 12, new Color(200, 200, 210), new Color(0, 0, 0, 0));
            lines.add(hint);
            width = Math.max(width, hint.getWidth());
            height += hint.getHeight();
        } else if (!lines.isEmpty()) {
            height -= LINE_GAP;
        }

        width += PADDING * 2;
        height += PADDING * 2;

        GreenfootImage image = new GreenfootImage(width, height);
        image.setColor(BACKGROUND_COLOR);
        image.fill();
        image.setColor(BORDER_COLOR);
        for (int i = 0; i < BORDER_THICKNESS; i++) {
            image.drawRect(i, i, width - 1 - (i * 2), height - 1 - (i * 2));
        }

        int y = PADDING;
        for (GreenfootImage lineImage : lines) {
            image.drawImage(lineImage, (width - lineImage.getWidth()) / 2, y);
            y += lineImage.getHeight() + LINE_GAP;
        }

        setImage(image);
    }

    private List<String> wrapText(String text, int maxWidth) {
        List<String> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            result.add("");
            return result;
        }

        String[] paragraphs = text.split("\\n");
        for (String paragraph : paragraphs) {
            String[] words = paragraph.split(" ");
            StringBuilder current = new StringBuilder();

            for (String word : words) {
                String candidate = current.length() == 0 ? word : current + " " + word;
                GreenfootImage measure = new GreenfootImage(candidate, 16, TEXT_COLOR, new Color(0, 0, 0, 0));
                if (measure.getWidth() > maxWidth && current.length() > 0) {
                    result.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(candidate);
                }
            }

            result.add(current.toString());
        }

        return result;
    }
}