package competition.calendarofcompetition;

import java.util.List;

public record CalendarRound(int number, boolean played, List<CalendarMatch> matches) {
}
