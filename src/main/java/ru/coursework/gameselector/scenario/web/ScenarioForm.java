package ru.coursework.gameselector.scenario.web;

import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import ru.coursework.gameselector.scenario.application.*;
import ru.coursework.gameselector.scenario.domain.*;

/** SSR state, independent of JPA. Codes/directions are assigned by the server, never bound. */
public class ScenarioForm {
    @NotBlank @Size(max=200) private String name;
    @PositiveOrZero private Long version;
    @Valid @Size(min=8,max=8) private final List<Row> rows=new ArrayList<>();
    @Size(max=100) private Set<@NotNull @Positive Long> preferredGenreIds=new HashSet<>();
    @Size(max=100) private Set<@NotNull @Positive Long> excludedGenreIds=new HashSet<>();
    @Size(max=32) private Set<@NotBlank @Size(max=32) String> allowedPlatforms=new HashSet<>();
    @Size(max=200) private Set<@NotBlank @Size(max=32) String> allowedLanguages=new HashSet<>();
    @Size(max=32) private Set<@NotBlank @Size(max=32) String> allowedModes=new HashSet<>();
    @Size(max=32) private Set<@NotBlank @Size(max=32) String> allowedAgeRatings=new HashSet<>();
    public ScenarioForm(){for(var code:CriterionCode.values()){rows.add(new Row(code));}}
    public String getName(){return name;} public void setName(String value){name=value;}
    public Long getVersion(){return version;} public void setVersion(Long value){version=value;}
    public List<Row> getRows(){return rows;}
    public Set<Long> getPreferredGenreIds(){return preferredGenreIds;} public void setPreferredGenreIds(Set<Long> value){preferredGenreIds=value;}
    public Set<Long> getExcludedGenreIds(){return excludedGenreIds;} public void setExcludedGenreIds(Set<Long> value){excludedGenreIds=value;}
    public Set<String> getAllowedPlatforms(){return allowedPlatforms;} public void setAllowedPlatforms(Set<String> value){allowedPlatforms=value;}
    public Set<String> getAllowedLanguages(){return allowedLanguages;} public void setAllowedLanguages(Set<String> value){allowedLanguages=value;}
    public Set<String> getAllowedModes(){return allowedModes;} public void setAllowedModes(Set<String> value){allowedModes=value;}
    public Set<String> getAllowedAgeRatings(){return allowedAgeRatings;} public void setAllowedAgeRatings(Set<String> value){allowedAgeRatings=value;}
    public ScenarioCreateRequest request(){
        return new ScenarioCreateRequest(name,rows.stream().filter(Row::isConfigured).map(row->
            new ScenarioCriterionRequest(row.code,row.code.goalType(),row.enabled,row.weight,row.target,row.min,row.max)).toList(),
            preferredGenreIds,new ScenarioFilters(allowedPlatforms,allowedLanguages,allowedModes,allowedAgeRatings,excludedGenreIds));
    }
    public static ScenarioForm from(ScenarioResponse source){
        var form=new ScenarioForm();form.name=source.name();form.version=source.version();
        form.rows.forEach(row->row.enabled=false);
        for(var entry:source.criteria()){
            var goal=entry.goal();var row=form.rows.get(goal.code().ordinal());
            row.enabled=goal.enabled();row.weight=goal.weight();row.target=goal.target();row.min=goal.min();row.max=goal.max();
        }
        source.preferredGenres().forEach(genre->form.preferredGenreIds.add(genre.id()));
        form.allowedPlatforms=new HashSet<>(source.filters().allowedPlatforms());form.allowedLanguages=new HashSet<>(source.filters().allowedLanguages());
        form.allowedModes=new HashSet<>(source.filters().allowedModes());form.allowedAgeRatings=new HashSet<>(source.filters().allowedAgeRatings());
        form.excludedGenreIds=new HashSet<>(source.filters().excludedGenreIds());return form;
    }
    public static class Row {
        private final CriterionCode code;
        private boolean enabled=true;
        @NotNull @Min(1) @Max(5) private Integer weight=1;
        private BigDecimal target,min,max;
        Row(CriterionCode code){this.code=code;}
        public CriterionCode getCode(){return code;}
        public boolean isEnabled(){return enabled;} public void setEnabled(boolean value){enabled=value;}
        public Integer getWeight(){return weight;} public void setWeight(Integer value){weight=value;}
        public BigDecimal getTarget(){return target;} public void setTarget(BigDecimal value){target=value;}
        public BigDecimal getMin(){return min;} public void setMin(BigDecimal value){min=value;}
        public BigDecimal getMax(){return max;} public void setMax(BigDecimal value){max=value;}
        public boolean isRange(){return code.goalType()==GoalType.RANGE;}
        public boolean isIntegerTarget(){return code==CriterionCode.DIFFICULTY||code==CriterionCode.RELEASE_YEAR;}
        public boolean isConfigured(){return enabled||target!=null||min!=null||max!=null||(weight!=null&&weight!=1);}
        public String getLabel(){return switch(code){
            case PRICE_RUB->"Цена — не дороже B рублей (B > 0)";
            case PLAYER_RATING->"Отзывы игроков — не ниже R %";
            case CRITIC_RATING->"Оценка критиков — не ниже C из 100";
            case MAIN_STORY_HOURS->"Основное прохождение — от Lmin до Lmax часов";
            case GENRE_MATCH->"Соответствие выбранным жанрам — не ниже G %";
            case DIFFICULTY->"Сложность — желательно D из 5";
            case RELEASE_YEAR->"Год выпуска — не ранее Y";
            case DISK_GB->"Место на диске — не более H ГБ (H > 0)";};}
        public String getMinimum(){return switch(code){
            case PRICE_RUB,DISK_GB->"0.000001";case DIFFICULTY->"1";case RELEASE_YEAR->"1950";default->"0";};}
        public String getMaximum(){return switch(code){
            case PLAYER_RATING,CRITIC_RATING,GENRE_MATCH->"100";case DIFFICULTY->"5";default->null;};}
    }
}
