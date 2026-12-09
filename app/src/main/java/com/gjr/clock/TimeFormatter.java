package com.gjr.clock;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 时间格式化。
 *
 * 12 小时制把「上午/下午」拆成独立的一段文字，不塞进主时间串：
 * 否则 hh:mm:ss a 会让整行宽度忽宽忽窄（中文「上午」比数字宽得多），
 * 配合 autoSize 会导致字号跳变；拆开后主时间宽度恒定。
 */
final class TimeFormatter {

    private final SimpleDateFormat timeFormat;
    private final SimpleDateFormat dateFormat;
    private final SimpleDateFormat amPmFormat;
    private final boolean showAmPm;
    private final Date reuse = new Date();

    TimeFormatter(boolean is24Hour, boolean showSeconds) {
        Locale locale = Locale.getDefault();
        String timePattern;
        if (is24Hour) {
            timePattern = showSeconds ? "HH:mm:ss" : "HH:mm";
        } else {
            timePattern = showSeconds ? "hh:mm:ss" : "hh:mm";
        }
        timeFormat = new SimpleDateFormat(timePattern, locale);
        dateFormat = new SimpleDateFormat("yyyy-MM-dd EEEE", locale);
        amPmFormat = new SimpleDateFormat("a", locale);
        showAmPm = !is24Hour;
    }

    String time(long millis) {
        reuse.setTime(millis);
        return timeFormat.format(reuse);
    }

    String date(long millis) {
        reuse.setTime(millis);
        return dateFormat.format(reuse);
    }

    String amPm(long millis) {
        if (!showAmPm) return "";
        reuse.setTime(millis);
        return amPmFormat.format(reuse);
    }

    boolean showsAmPm() {
        return showAmPm;
    }
}
