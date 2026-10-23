package competition.calendarofcompetition;

import java.util.List;

/** The rounds of a competition that have at least one match, in the order of their numbers. */
public record Calendar(List<CalendarRound> rounds) {
}
