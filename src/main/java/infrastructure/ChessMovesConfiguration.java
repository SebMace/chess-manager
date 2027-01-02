package infrastructure;

import chessmoves.addvariation.AddVariation;
import chessmoves.addvariation.rest.AddVariationController;
import chessmoves.chesslib.ChesslibPgnReader;
import chessmoves.chesslib.ChesslibRules;
import chessmoves.entergame.EnterGame;
import chessmoves.commentmove.CommentMove;
import chessmoves.commentmove.rest.CommentMoveController;
import chessmoves.deletegame.DeleteGame;
import chessmoves.deletegame.rest.DeleteGameController;
import chessmoves.entergame.rest.EnterGameController;
import chessmoves.evaluateposition.EvaluatePosition;
import chessmoves.evaluateposition.rest.EvaluatePositionController;
import chessmoves.judgemove.JudgeMove;
import chessmoves.judgemove.rest.JudgeMoveController;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.rest.KeepGameController;
import chessmoves.keptgames.ConsultKeptGames;
import chessmoves.keptgames.rest.ConsultKeptGamesController;
import chessmoves.persistence.JdbcKeptGames;
import chessmoves.ports.KeptGames;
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
    KeptGames keptGames(JdbcClient jdbc) {
        return new JdbcKeptGames(jdbc);
    }

    @Bean
    KeepGame keepGame(KeptGames keptGames) {
        return new KeepGame(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    }

    @Bean
    KeepGameController keepGameController(KeepGame keepGame) {
        return new KeepGameController(keepGame);
    }

    @Bean
    ConsultKeptGames consultKeptGames(KeptGames keptGames) {
        return new ConsultKeptGames(keptGames);
    }

    @Bean
    ConsultKeptGamesController consultKeptGamesController(ConsultKeptGames consultKeptGames) {
        return new ConsultKeptGamesController(consultKeptGames);
    }

    @Bean
    AddVariation addVariation(KeptGames keptGames) {
        return new AddVariation(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    }

    @Bean
    AddVariationController addVariationController(AddVariation addVariation) {
        return new AddVariationController(addVariation);
    }

    @Bean
    JudgeMove judgeMove(KeptGames keptGames) {
        return new JudgeMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    }

    @Bean
    JudgeMoveController judgeMoveController(JudgeMove judgeMove) {
        return new JudgeMoveController(judgeMove);
    }

    @Bean
    CommentMove commentMove(KeptGames keptGames) {
        return new CommentMove(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    }

    @Bean
    CommentMoveController commentMoveController(CommentMove commentMove) {
        return new CommentMoveController(commentMove);
    }

    @Bean
    EvaluatePosition evaluatePosition(KeptGames keptGames) {
        return new EvaluatePosition(new ChesslibPgnReader(), new ChesslibRules(), keptGames);
    }

    @Bean
    EvaluatePositionController evaluatePositionController(EvaluatePosition evaluatePosition) {
        return new EvaluatePositionController(evaluatePosition);
    }

    @Bean
    DeleteGame deleteGame(KeptGames keptGames) {
        return new DeleteGame(keptGames);
    }

    @Bean
    DeleteGameController deleteGameController(DeleteGame deleteGame) {
        return new DeleteGameController(deleteGame);
    }
}
