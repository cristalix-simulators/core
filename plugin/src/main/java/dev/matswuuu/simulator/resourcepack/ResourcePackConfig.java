package dev.matswuuu.simulator.resourcepack;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResourcePackConfig {

    @NotBlank
    private String url;
    private String hash;

    public void setUrl(String url) {
        this.url = url.replace("rustorage", "storage");
    }

}
