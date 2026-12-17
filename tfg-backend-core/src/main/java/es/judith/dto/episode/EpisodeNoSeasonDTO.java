package es.judith.dto.episode;

import com.fasterxml.jackson.annotation.JsonInclude;
import es.judith.domain.Episode;
import es.judith.dto.GenericDTO;
import es.judith.dto.character.CharacterDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

@Schema(
    name = "EpisodeNoSeasonDTO",
    description = "Data transfer object. Episode without season info")
@EqualsAndHashCode(callSuper = true)
@Data
public class EpisodeNoSeasonDTO extends GenericDTO<Episode> {
  @Serial private static final long serialVersionUID = -637798618800399514L;

  @Schema(description = "Episode identification")
  @NotNull
  private Long id;

  @Schema(description = "Episode number")
  @NotNull
  private Integer episodeNum;

  @Schema(description = "Episode title")
  @NotNull
  private String title;

  @Schema(description = "Episode summary")
  @NotNull
  private String summary;

  @Schema(description = "Episode season id")
  @NotNull
  private Long seasonId;

  @Schema(hidden = true)
  @JsonInclude(JsonInclude.Include.NON_NULL)
  @NotNull
  private List<CharacterDTO> characters;
}
