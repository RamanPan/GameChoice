package ru.coursework.gameselector.scenario.web;

import java.beans.PropertyEditorSupport;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import ru.coursework.gameselector.catalog.application.*;
import ru.coursework.gameselector.scenario.application.*;
import ru.coursework.gameselector.scenario.domain.CriterionCode;
import ru.coursework.gameselector.selection.application.*;
import ru.coursework.gameselector.shared.application.ApiException;

@Controller
public class ScenarioPages {
    private final ScenarioService scenarios;
    private final SelectionService selections;
    private final CatalogReferenceService refs;
    private final Clock clock;
    private static final Set<String> FIELDS=fields();
    public ScenarioPages(ScenarioService scenarios,SelectionService selections,CatalogReferenceService refs,Clock clock){
        this.scenarios=scenarios;this.selections=selections;this.refs=refs;this.clock=clock;
    }
    private static Set<String> fields(){
        Set<String> result=new HashSet<>(List.of("name","version","preferredGenreIds","excludedGenreIds",
                "allowedPlatforms","allowedLanguages","allowedModes","allowedAgeRatings"));
        for(int i=0;i<8;i++){for(String field:List.of("enabled","weight","target","min","max")){result.add("rows["+i+"]."+field);}}
        return Set.copyOf(result);
    }
    @InitBinder("scenarioForm") void bind(WebDataBinder binder){
        binder.setAllowedFields(FIELDS.toArray(String[]::new));binder.setAutoGrowCollectionLimit(8);
        binder.registerCustomEditor(BigDecimal.class,new PropertyEditorSupport(){
            @Override public void setAsText(String text){setValue(text==null||text.isBlank()?null:new BigDecimal(text.strip()));}
            @Override public String getAsText(){return getValue()==null?"":getValue().toString();}
        });
    }
    @GetMapping("/scenarios")
    String list(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,Model model){
        var found=scenarios.listForBrowser(owner(jwt),page,size);model.addAttribute("listing",found.page());
        model.addAttribute("counts",found.activeCounts());return "scenario/list";
    }
    @GetMapping("/scenarios/new") String createForm(Model model){
        var form=new ScenarioForm();model.addAttribute("scenarioForm",form);options(model,null,form);return "scenario/form";
    }
    @GetMapping("/scenarios/{id}/edit") String edit(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,Model model){
        var source=scenarios.get(owner(jwt),id);var form=ScenarioForm.from(source);
        model.addAttribute("scenarioForm",form);options(model,source,form);return "scenario/form";
    }
    @PostMapping("/scenarios")
    String create(@AuthenticationPrincipal Jwt jwt,@Valid @ModelAttribute ScenarioForm scenarioForm,BindingResult errors,
            Model model,HttpServletRequest request,HttpServletResponse response,RedirectAttributes flash){
        return save(jwt,null,scenarioForm,errors,model,request,response,flash);
    }
    @PostMapping("/scenarios/{id}")
    String update(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@Valid @ModelAttribute ScenarioForm scenarioForm,
            BindingResult errors,Model model,HttpServletRequest request,HttpServletResponse response,RedirectAttributes flash){
        return save(jwt,id,scenarioForm,errors,model,request,response,flash);
    }
    private String save(Jwt jwt,UUID id,ScenarioForm form,BindingResult errors,Model model,HttpServletRequest request,
            HttpServletResponse response,RedirectAttributes flash){
        var source=id==null?null:scenarios.get(owner(jwt),id);
        for(String key:request.getParameterMap().keySet()){
            String field=key.startsWith("_")?key.substring(1):key;
            if(!FIELDS.contains(field)&&!key.equals("_csrf")){errors.reject("unsupported","Недопустимые поля формы.");}
        }
        if(id!=null&&form.getVersion()==null){errors.rejectValue("version","required","Версия обязательна. Обновите форму.");}
        if(!errors.hasErrors()){
            var dto=form.request();
            try{
                ScenarioResponse saved;
                if(id==null){saved=scenarios.create(owner(jwt),dto);}
                else{
                    var patch=new ScenarioPatchRequest();patch.setVersion(form.getVersion());patch.setName(dto.name());
                    patch.setCriteria(dto.criteria());patch.setFilters(dto.filters());
                    var previous=new HashSet<Long>();source.preferredGenres().forEach(genre->previous.add(genre.id()));
                    if(!previous.equals(dto.preferredGenreIds())){patch.setPreferredGenreIds(dto.preferredGenreIds());}
                    saved=scenarios.patch(owner(jwt),id,patch);
                }
                flash.addFlashAttribute("flash","Сценарий сохранён.");return "redirect:/scenarios/"+saved.id()+"/edit";
            }catch(ApiException error){
                if(error.getStatus().value()!=400&&error.getStatus().value()!=409){throw error;}
                response.setStatus(error.getStatus().value());mapErrors(error.getFieldErrors(),dto,errors);
                if(error.getFieldErrors().isEmpty()){errors.reject("conflict","Сценарий изменился. Обновите форму перед повторной записью.");}
            }
        }
        if(response.getStatus()<400){response.setStatus(400);}options(model,source,form);return "scenario/form";
    }
    private void mapErrors(Map<String,String> fields,ScenarioCreateRequest dto,BindingResult errors){
        fields.forEach((field,message)->{
            String path=field;
            if(field.startsWith("criteria[")){
                int end=field.indexOf(']');int index=Integer.parseInt(field.substring(9,end));
                path="rows["+dto.criteria().get(index).code().ordinal()+"]"+field.substring(end+1);
            }else if(field.startsWith("filters.")){path=field.substring(8);}
            if(FIELDS.contains(path)){errors.rejectValue(path,"invalid",message);}else{errors.reject("invalid",message);}
        });
    }
    @PostMapping("/scenarios/{id}/copy") String copy(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,RedirectAttributes flash){
        var copied=scenarios.copy(owner(jwt),id,null);flash.addFlashAttribute("flash","Создана независимая копия.");
        return "redirect:/scenarios/"+copied.id()+"/edit";
    }
    @PostMapping("/scenarios/{id}/delete") String delete(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,RedirectAttributes flash){
        scenarios.delete(owner(jwt),id);flash.addFlashAttribute("flash","Сценарий удалён. История сохранена.");return "redirect:/scenarios";
    }
    @PostMapping("/scenarios/{id}/run") String run(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
            Model model,HttpServletResponse response){
        var source=scenarios.get(owner(jwt),id);
        try {var result=selections.create(owner(jwt),id);return "redirect:/selections/"+result.id();}
        catch(ApiException error){
            if(error.getStatus().value()==503){response.setStatus(503);model.addAttribute("scenarioId",id);return "scenario/engine-error";}
            if(error.getStatus().value()!=400){throw error;}
            var form=ScenarioForm.from(source);model.addAttribute("scenarioForm",form);
            var errors=new org.springframework.validation.BeanPropertyBindingResult(form,"scenarioForm");
            model.addAttribute(BindingResult.MODEL_KEY_PREFIX+"scenarioForm",errors);
            mapErrors(error.getFieldErrors(),form.request(),errors);options(model,source,form);response.setStatus(400);return "scenario/form";
        }
    }
    /** Owner-scoped presentation of the immutable calculation result. */
    @GetMapping("/selections/{id}") String receipt(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,Model model){
        var result=selections.get(owner(jwt),id);model.addAttribute("result",result);
        model.addAttribute("goals",ru.coursework.gameselector.selection.web.ResultPresentation.goals(result));
        boolean scenarioAvailable=true;try{scenarios.get(owner(jwt),result.scenarioId());}catch(ApiException error){if(error.getStatus().value()!=404){throw error;}scenarioAvailable=false;}
        model.addAttribute("scenarioAvailable",scenarioAvailable);
        var labels=new HashMap<String,String>();
        labels.put("PLATFORM_MISMATCH","Не подходит платформа");labels.put("LANGUAGE_MISMATCH","Нет разрешённого языка");
        labels.put("MODE_MISMATCH","Не подходит режим игры");labels.put("AGE_RATING_MISMATCH","Не подходит или не указан возрастной рейтинг");
        labels.put("EXCLUDED_GENRE","Найден запрещённый жанр");
        for(var code:CriterionCode.values()){
            labels.put("MISSING_"+code.name(),"Нет данных: "+new ScenarioForm.Row(code).getLabel());
            labels.put("INVALID_"+code.name(),"Некорректные данные: "+new ScenarioForm.Row(code).getLabel());
        }
        model.addAttribute("reasonLabels",labels);return "scenario/receipt";
    }
    private UUID owner(Jwt jwt){return UUID.fromString(jwt.getSubject());}
    @GetMapping("/selections/{id}/compare") String compare(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
            @RequestParam(required=false) java.util.List<Long> gameIds,Model model){
        var result=selections.get(owner(jwt),id);
        model.addAttribute("result",result);model.addAttribute("goals",ru.coursework.gameselector.selection.web.ResultPresentation.goals(result));
        model.addAttribute("compared",ru.coursework.gameselector.selection.web.ResultPresentation.comparison(result,gameIds));
        return "selection/compare";
    }
    @GetMapping("/selections") String history(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,Model model){
        model.addAttribute("history",selections.historyForBrowser(owner(jwt),page,size));return "selection/history";
    }
    public record GenreOption(Long id,String name){}
    private void options(Model model,ScenarioResponse source,ScenarioForm form){
        model.addAttribute("scenarioId",source==null?null:source.id());model.addAttribute("readiness",source==null?null:source.readiness());
        model.addAttribute("weights",List.of(1,2,3,4,5));model.addAttribute("maxYear",Year.now(clock).getValue()+1);
        var available=new TreeMap<Long,GenreOption>();refs.genres().forEach(genre->available.put(genre.id(),new GenreOption(genre.id(),genre.name())));
        var preferred=new TreeMap<>(available);
        if(source!=null){source.preferredGenres().forEach(genre->preferred.put(genre.id(),new GenreOption(genre.id(),genre.name())));}
        for(Long id:form.getPreferredGenreIds()){if(id!=null){preferred.putIfAbsent(id,new GenreOption(id,"Недоступный жанр "+id+" — снимите выбор"));}}
        for(Long id:form.getExcludedGenreIds()){if(id!=null){available.putIfAbsent(id,new GenreOption(id,"Недоступный жанр "+id+" — снимите выбор"));}}
        model.addAttribute("preferredOptions",List.copyOf(preferred.values()));model.addAttribute("genres",List.copyOf(available.values()));
        model.addAttribute("platforms",refs.platforms());model.addAttribute("languages",refs.languages());model.addAttribute("modes",refs.modes());model.addAttribute("ageRatings",refs.ageRatings());
    }
}
