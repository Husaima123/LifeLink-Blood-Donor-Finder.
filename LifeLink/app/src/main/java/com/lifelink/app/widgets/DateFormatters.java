package com.lifelink.app.widgets;

import java.text.DateFormat;
import java.util.Date;

final class DateFormatters {
    private DateFormatters() { }

    static String mediumDate(long timestamp) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(new Date(timestamp));
    }
}
