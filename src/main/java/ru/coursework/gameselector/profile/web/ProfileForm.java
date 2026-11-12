package ru.coursework.gameselector.profile.web;
import java.math.BigDecimal;
import java.util.Set;
import jakarta.validation.constraints.*;
import ru.coursework.gameselector.profile.application.*;

public class ProfileForm extends ProfilePatch {
    @Size(max=120) private String cpu;
    @Size(max=120) private String gpu;
    @DecimalMin("0") @DecimalMax("1048576") private BigDecimal ramGb;
    @DecimalMin("0") @DecimalMax("1048576") private BigDecimal diskGb;
    public ProfileForm() {
        setPreferredGenreIds(Set.of()); setPreferredLanguages(Set.of()); setPreferredPlatforms(Set.of());
    }
    public String getCpu(){return cpu;} public void setCpu(String value){cpu=value;}
    public String getGpu(){return gpu;} public void setGpu(String value){gpu=value;}
    public BigDecimal getRamGb(){return ramGb;} public void setRamGb(BigDecimal value){ramGb=value;}
    public BigDecimal getDiskGb(){return diskGb;} public void setDiskGb(BigDecimal value){diskGb=value;}
    public ProfilePatch patch() {
        var patch=new ProfilePatch(); patch.setDisplayName(getDisplayName());
        patch.setPreferredGenreIds(getPreferredGenreIds()); patch.setPreferredLanguages(getPreferredLanguages());
        patch.setPreferredPlatforms(getPreferredPlatforms());
        patch.setComputerCharacteristics(new ComputerCharacteristics(cpu,gpu,ramGb,diskGb));
        return patch;
    }
    public static ProfileForm from(ProfileResponse profile) {
        var form=new ProfileForm(); form.setDisplayName(profile.displayName());
        form.setPreferredGenreIds(profile.preferredGenreIds()); form.setPreferredLanguages(profile.preferredLanguages());
        form.setPreferredPlatforms(profile.preferredPlatforms());
        var pc=profile.computerCharacteristics();
        if(pc!=null){form.setCpu(pc.cpu());form.setGpu(pc.gpu());form.setRamGb(pc.ramGb());form.setDiskGb(pc.diskGb());}
        return form;
    }
}
