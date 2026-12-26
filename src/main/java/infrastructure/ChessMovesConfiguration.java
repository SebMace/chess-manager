package infrastructure;

import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.entergame.EnterGame;
import chessmoves.entergame.rest.EnterGameController;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.rest.KeepGameController;
import chessmoves.persistence.JdbcKeptGames;
import chessmoves.replaygame.ReplayGame;
import chessmoves.replaygame.rest.ReplayGameController;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
class ChessMovesConfiguration {
    @Bean
    ReplayGame replayGame() {
        return new ReplayGame(new ChesslibPgnReader(), new ChesslibRules());
    }

    @Bean
    ReplayGameController replayGameController(ReplayGame replayGame) {
        return new ReplayGameController(replayGame);
    }

    @Bean
    EnterGame enterGame() {
        return new EnterGame(new ChesslibRules());
    }

    @Bean
    EnterGameController enterGameController(EnterGame enterGame) {
        return new EnterGameController(enterGame);
    }

    @Bean
    KeepGame keepGame(JdbcClient jdbc) {
        return new KeepGame(new ChesslibRules(), new JdbcKeptGames(jdbc));
    }

    @Bean
    KeepGameController keepGameController(KeepGame keepGame) {
        return new KeepGameController(keepGame);
    }
}
