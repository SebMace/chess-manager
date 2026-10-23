package competition.calendarofcompetition;

import java.time.LocalDate;

public record CalendarMatch(LocalDate date, CalendarTeam home, CalendarTeam away) {
}
