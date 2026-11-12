package ru.coursework.gameselector.catalog.web;
import java.time.Instant;
import java.util.Set;
import org.springframework.beans.BeanUtils;
import ru.coursework.gameselector.catalog.application.*;
/** SSR binding adapter. Validation and domain rules remain in the existing DTO/services. */
public class GameForm extends GameUpdateRequest {
    public GameForm() {setVersion(0L);setGenreIds(Set.of());setPlatforms(Set.of());setLanguages(Set.of());setModes(Set.of());setDemo(false);setDataSource("MANUAL");setDataUpdatedAt(Instant.now());}
    public GameCreateRequest createRequest(){var result=new GameCreateRequest();BeanUtils.copyProperties(this,result);return result;}
    public static GameForm from(GameResponse source){
        var form=new GameForm();
        form.setVersion(source.version());form.setTitle(source.title());form.setDescription(source.description());
        form.setReleaseYear(source.releaseYear());form.setDeveloper(source.developer());form.setPublisher(source.publisher());
        form.setCoverUrl(source.coverUrl());form.setSourceUrl(source.sourceUrl());form.setPriceRub(source.priceRub());
        form.setPlayerRating(source.playerRating());form.setCriticRating(source.criticRating());
        form.setCriticRatingSource(source.criticRatingSource());form.setCriticRatingUpdatedAt(source.criticRatingUpdatedAt());
        form.setMainStoryHours(source.mainStoryHours());form.setDifficulty(source.difficulty());form.setDiskGb(source.diskGb());
        form.setMinSystemRequirements(source.minSystemRequirements());form.setAgeRating(source.ageRating());
        form.setGenreIds(source.genres().stream().map(GenreResponse::id).collect(java.util.stream.Collectors.toSet()));
        form.setPlatforms(Set.copyOf(source.platforms()));form.setLanguages(Set.copyOf(source.languages()));form.setModes(Set.copyOf(source.modes()));
        form.setDataSource(source.dataSource());form.setDataUpdatedAt(source.dataUpdatedAt());form.setDemo(source.demo());return form;
    }
}
