package es.judith.controller.impl;

import es.judith.bo.*;
import es.judith.controller.FavouriteController;
import es.judith.domain.Favourite;
import es.judith.domain.Show;
import es.judith.domain.user.User;
import es.judith.dto.favourite.FavouriteDTO;
import es.judith.dto.favourite.FavouriteInputDTO;
import es.judith.exceptions.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/favourites")
@Tag(name = "favourites")
public class FavouriteControllerImpl implements FavouriteController {

  @Serial
  private static final long serialVersionUID = -7635624792960377064L;
  private static final Logger LOG = LoggerFactory.getLogger(FavouriteControllerImpl.class);
  private final transient FavouriteBO bo;
  private final transient ShowBO showBO;
  private final transient AuthBO authBO;
  private final transient FriendBO friendBO;
  private final transient UserBO userBO;

  public FavouriteControllerImpl(FavouriteBO bo, UserBO userBO, ShowBO showBO, AuthBO authBO, FriendBO friendBO) {
    this.bo = bo;
    this.showBO = showBO;
    this.authBO = authBO;
    this.friendBO = friendBO;
    this.userBO = userBO;
  }

  @Override
  @Operation(method = "GET", summary = "Get all favourites by user id")
  @ApiResponse(
      responseCode = "200",
      description = "OK",
      content = {
        @Content(
            mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = FavouriteDTO.class))),
      })
  @ApiResponse(
          responseCode = "404",
          description = "Not Found",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = {@Content(schema = @Schema(hidden = true))})
  @SecurityRequirement(name = "Authorization")
  @GetMapping("/{userId}")
  public ResponseEntity<Page<FavouriteDTO>> findAllByUser(
          @PathVariable Long userId,
          @Parameter @RequestParam(defaultValue = "0") Integer page,
          @Parameter @RequestParam(defaultValue = "20") Integer size,
          @PageableDefault(size = 20) Pageable pageable) {
    if (userBO.findOne(userId) == null) {
      throw new NotExistingIdException(
              "User with id " + userId + " does not exist"
      );
    }
    User currentUser = authBO.getCurrentUser();
    if (!Objects.equals(currentUser.getId(), userId) && !friendBO.checkIfFriend(currentUser.getId(), userId)) {
      throw new ForbiddenException("Operation not allowed");
    }
    LOG.debug("Fetching results with user id {}", userId);
    List<Favourite> favouriteList = bo.findAllByUser(userId);
    List<FavouriteDTO> convertedFavouriteList = new ArrayList<>();
    for (Favourite favourite : favouriteList) {
      FavouriteDTO favouriteDTO = new FavouriteDTO();
      favouriteDTO.loadFromDomain(favourite);
      convertedFavouriteList.add(favouriteDTO);
    }
    int start = (int)pageable.getOffset();
    int end = Math.min((start + pageable.getPageSize()), convertedFavouriteList.size());
    Page<FavouriteDTO> pagedConvertedFavouriteList = new PageImpl<>(convertedFavouriteList.subList(start, end), pageable, convertedFavouriteList.size());
    return ResponseEntity.ok(pagedConvertedFavouriteList);
  }

  @Override
  @Operation(method = "GET", summary = "Get a favourited show by user identification and show identification")
  @ApiResponse(
          responseCode = "200",
          description = "OK",
          content = {
                  @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = FavouriteDTO.class)),
          })
  @ApiResponse(
          responseCode = "404",
          description = "Not Found",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = {@Content(schema = @Schema(hidden = true))})
  @SecurityRequirement(name = "Authorization")
  @GetMapping("/{userId}/{showId}")
  public ResponseEntity<FavouriteDTO> findByUserIdAndShowId(
          @PathVariable Long userId,
          @PathVariable Long showId
  ) {
    User currentUser = authBO.getCurrentUser();
    if (!Objects.equals(currentUser.getId(), userId)) {
      throw new ForbiddenException("Operation not allowed");
    }
    LOG.debug("Fetching results with user id {} and show id {}", userId, showId);
    Favourite favourite = bo.findByUserIdAndShowId(userId, showId);
    if (favourite == null) {
      throw new NotFoundException("Favourite with show id " + showId + " and userId " + userId + " not found");
    }
    FavouriteDTO favouriteDTO = new FavouriteDTO();
    favouriteDTO.loadFromDomain(favourite);
    return ResponseEntity.ok(favouriteDTO);
  }

  @Override
  @Operation(method = "POST", summary = "Save a favourite")
  @ApiResponse(
      responseCode = "204",
      description = "No Content",
      content = {@Content(schema = @Schema(implementation = Favourite.class))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "409",
          description = "Conflict",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "400",
          description = "Bad Request",
          content = {@Content(schema = @Schema(hidden = true))})
  @SecurityRequirement(name = "Authorization")
  @PostMapping
  public ResponseEntity<Favourite> add(@RequestBody FavouriteInputDTO favouriteDTO) {
    if (!favouriteDTO.allFieldsArePresent()) {
      throw new BadInputException("All fields must be present in request body");
    }
    Show show = showBO.findOne(favouriteDTO.getShowId());
    if (show == null) {
      throw new NotExistingIdException(
          "Show with id " + favouriteDTO.getShowId() + " does not exist");
    }
    User user = authBO.getCurrentUser();
    List<Favourite> userFavourites = bo.findAllByUser(user.getId());
    for (Favourite userFavourite : userFavourites) {
      if (Objects.equals(userFavourite.getShow().getId(), favouriteDTO.getShowId())) {
        throw new AlreadyExistsException("Show already favourited");
      }
    }
    Favourite favourite = favouriteDTO.obtainDomainObject();
    favourite.setShow(show);
    favourite.setUser(user);
    LOG.debug("FavouriteControllerImpl: Saving data");
    bo.save(favourite);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
  }

  @Override
  @Operation(method = "DELETE", summary = "Delete a favourite", parameters = @Parameter(ref = "id"))
  @ApiResponse(
      responseCode = "204",
      description = "No content",
      content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
      responseCode = "404",
      description = "Not found",
      content = @Content(schema = @Schema(hidden = true)))
  @SecurityRequirement(name = "Authorization")
  @DeleteMapping("/{id}")
  public ResponseEntity<FavouriteDTO> delete(@PathVariable Long id) {
    if (!bo.exists(id)) {
      throw new NotFoundException("Favourite with id " + id + " does not exist");
    }
    if (!Objects.equals(bo.findOne(id).getUser().getId(), authBO.getCurrentUser().getId())) {
      throw new ForbiddenException("Operation not allowed");
    }
    LOG.debug("FavouriteControllerImpl: Deleting data with id {}", id);
    bo.delete(id);
    return ResponseEntity.noContent().build();
  }
}
