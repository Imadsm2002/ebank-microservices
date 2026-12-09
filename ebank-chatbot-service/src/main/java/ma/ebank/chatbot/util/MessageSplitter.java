package ma.ebank.chatbot.util;

import java.util.ArrayList;
import java.util.List;

/** Découpe une longue réponse en morceaux (Telegram : 4096 caractères max, Discord : 2000). */
public final class MessageSplitter {

    private MessageSplitter() {
    }

    public static List<String> split(String text, int maxLength) {
        List<String> parts = new ArrayList<>();
        if (text == null || text.isBlank()) {
            parts.add("(réponse vide)");
            return parts;
        }
        String remaining = text;
        while (remaining.length() > maxLength) {
            int cut = remaining.lastIndexOf('\n', maxLength);
            if (cut <= 0) cut = remaining.lastIndexOf(' ', maxLength);
            if (cut <= 0) cut = maxLength;
            parts.add(remaining.substring(0, cut));
            remaining = remaining.substring(cut).stripLeading();
        }
        if (!remaining.isEmpty()) parts.add(remaining);
        return parts;
    }
}
