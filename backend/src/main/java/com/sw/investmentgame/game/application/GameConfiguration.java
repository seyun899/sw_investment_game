package com.sw.investmentgame.game.application;

import com.sw.investmentgame.game.domain.GameFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("db")
public class GameConfiguration {

    @Bean
    public GameFactory gameFactory() {
        return new GameFactory();
    }
}
