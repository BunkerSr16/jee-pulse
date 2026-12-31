package io.github.bunkersr16.jeepulse;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Decides which notices deserve an alert. Plain Java so it can be tested without a phone. */
final class NewNotices {
    static final class Notice {
        final String id, source, title, url;
        Notice(String id, String source, String title, String url) {
            this.id = id; this.source = source; this.title = title; this.url = url;
        }
    }

    /**
     * The first time a portal delivers notices they are recorded silently, so installing the app
     * (or a portal recovering after its first failed check) does not flood the phone.
     * Both sets are updated in place.
     */
    static List<Notice> pick(List<Notice> feed, Set<String> seen, Set<String> knownSources) {
        List<Notice> fresh = new ArrayList<>();
        List<String> newSources = new ArrayList<>();
        for (Notice n : feed) {
            boolean unseen = seen.add(n.id);
            if (!knownSources.contains(n.source)) newSources.add(n.source);
            else if (unseen) fresh.add(n);
        }
        knownSources.addAll(newSources);
        return fresh;
    }
}
