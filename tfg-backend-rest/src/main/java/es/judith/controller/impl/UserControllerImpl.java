package es.judith.controller.impl;

import es.judith.bo.AuthBO;
import es.judith.bo.JwtBO;
import es.judith.domain.Role;
import es.judith.dto.user.UserDTO;
import es.judith.dto.user.UserInputDTO;
import es.judith.dto.user.UserProfileDTO;
import es.judith.exceptions.*;
import es.judith.utils.ImageUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import es.judith.bo.UserBO;
import es.judith.controller.UserController;
import es.judith.domain.user.User;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.io.Serial;
import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api/users")
@Tag(name = "users")

public class UserControllerImpl implements UserController {

  @Serial
  private static final long serialVersionUID = 7518371839272971029L;
  private final UserBO userBO;
  private final transient AuthBO authBO;
  private final transient JwtBO jwtBO;
  private static final Logger LOG = LoggerFactory.getLogger(UserControllerImpl.class);

  public UserControllerImpl(UserBO bo, AuthBO authBO, JwtBO jwtBO) {
    this.userBO = bo;
    this.authBO = authBO;
    this.jwtBO = jwtBO;
  }

  @Override
  @Operation(method = "POST", summary = "Get user token")
  @ApiResponse(
          responseCode = "200",
          description = "OK",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = {@Content(schema = @Schema(hidden = true))})
  @PostMapping("/login")
  public ResponseEntity<Map<String, String>> login(@RequestBody UserInputDTO userInputDTO) {
    boolean areCredentialsCorrect = authBO.verifyCredentials(userInputDTO.getEmail(), userInputDTO.getPassword());
    if (areCredentialsCorrect){
      String token = jwtBO.generateToken(userInputDTO.getEmail());
      Map<String, String> generatedToken = new HashMap<>();
      generatedToken.put("token", token);
      LOG.debug("UserControllerImpl: Generating new token for user");
      return ResponseEntity.status(HttpStatus.OK).body(generatedToken);
    }
    throw new ForbiddenException("Login failed. Invalid credentials");
  }

  @Override
  @PostMapping("/register")
  @Operation(method = "POST", summary = "Register a new user")
  @ApiResponse(
          responseCode = "201",
          description = "Created",
          content = {@Content(schema = @Schema(implementation = User.class))})
  @ApiResponse(
          responseCode = "409",
          description = "Conflict",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "400",
          description = "Bad Request",
          content = @Content(schema = @Schema(hidden = true)))
  public ResponseEntity<User> register(@RequestBody UserInputDTO userDTO) {
    if (!userDTO.allFieldsArePresent()) {
      throw new BadInputException("All fields must be present in request body");
    }
    if (userBO.checkForIllegalStrings(userDTO.getEmail(), "email")) {
      throw new BadInputException("Email contains illegal characters or exceeds 100 character length");
    }
    if (userBO.checkForIllegalStrings(userDTO.getUsername(), "username")) {
      throw new BadInputException("Username contains illegal characters or exceeds 20 character length");
    }
    if (userBO.checkForIllegalStrings(userDTO.getPassword(), "password")) {
      throw new BadInputException("Password contains illegal characters, exceeds 100 character length, or length is lower than 8");
    }
    if (userBO.checkForIllegalStrings(userDTO.getBiography(), "biography")) {
      throw new BadInputException("Biography contains illegal characters or exceeds 255 character length");
    }
    User dbUser = userBO.findByEmail(userDTO.getEmail());
    if (dbUser != null) {
      throw new AlreadyExistsException(
              "User with email " + userDTO.getEmail() + " already exists");
    }
    dbUser = userBO.findByUsername(userDTO.getUsername());
    if (dbUser != null) {
      throw new AlreadyExistsException(
              "User with username " + userDTO.getUsername() + " already exists");
    }
    userDTO.setPassword(authBO.encryptPassword(userDTO.getPassword()));
    userDTO.setRole(Role.USER);
    LOG.debug("UserControllerImpl: Registering new user");
    User newUser = userDTO.obtainDomainObject();
    userBO.save(newUser);
    URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(newUser.getId())
            .toUri();
    return ResponseEntity.status(HttpStatus.CREATED).location(location).body(newUser);
  }

  @Operation(method = "GET", summary = "Fetch data of users by username")
  @ApiResponse(
          responseCode = "200",
          description = "OK",
          content = {@Content(schema = @Schema(implementation = UserDTO.class))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @SecurityRequirement(name = "Authorization")
  @GetMapping("/search")
  public ResponseEntity<Page<UserProfileDTO>> findAllByUsername(
          @Parameter @RequestParam(defaultValue = "") String username,
          @Parameter @RequestParam(defaultValue = "0") Integer page,
          @Parameter @RequestParam(defaultValue = "20") Integer size,
          @PageableDefault(size = 20) Pageable pageable) {
    List<User> userList = userBO.findAllByUsername(username);
    List<UserProfileDTO> convertedUserList = new ArrayList<>();
    for (User user : userList) {
      UserProfileDTO userDTO = new UserProfileDTO();
      userDTO.loadFromDomain(user);
      if (userDTO.getImageData() != null) {
        String userImageDownloadUrl = userBO.generateImageUrl(userDTO.getId());
        userDTO.setImageUrl(userImageDownloadUrl);
      }
      convertedUserList.add(userDTO);
    }
    int start = (int)pageable.getOffset();
    int end = Math.min((start + pageable.getPageSize()), convertedUserList.size());
    Page<UserProfileDTO> pagedConvertedUserList = new PageImpl<>(convertedUserList.subList(start, end), pageable, convertedUserList.size());
    return ResponseEntity.ok(pagedConvertedUserList);
  }

  @Operation(method = "GET", summary = "Fetch data of currently logged in user")
  @ApiResponse(
      responseCode = "200",
      description = "OK",
      content = {@Content(schema = @Schema(implementation = UserDTO.class))})
  @ApiResponse(
      responseCode = "401",
      description = "Unauthorized",
      content = {@Content(schema = @Schema(hidden = true))})
  @SecurityRequirement(name = "Authorization")
  @GetMapping
  public ResponseEntity<UserDTO> getLoggedUser() {
    UserDTO userDTO = new UserDTO();
    User user = authBO.getCurrentUser();
    userDTO.loadFromDomain(user);
    if (userDTO.getImageData() != null) {
      String userImageDownloadUrl = userBO.generateImageUrl(userDTO.getId());
      userDTO.setImageUrl(userImageDownloadUrl);
    }
    LOG.debug("UserControllerImpl: Getting currently logged in user info with id {}", user.getId());
    return ResponseEntity.status(HttpStatus.OK).body(userDTO);
  }

  @Operation(method = "GET", summary = "Fetch data of another user")
  @ApiResponse(
          responseCode = "200",
          description = "OK",
          content = {@Content(schema = @Schema(implementation = UserProfileDTO.class))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "404",
          description = "Not Found",
          content = {@Content(schema = @Schema(hidden = true))})
  @GetMapping("/profile/{userId}")
  public ResponseEntity<UserProfileDTO> getUser(@PathVariable Long userId) {
    UserProfileDTO userDTO = new UserProfileDTO();
    User user = userBO.findOne(userId);
    if (user == null) {
      throw new NotFoundException();
    }
    LOG.debug("UserControllerImpl: Getting user profile with id {}", user.getId());
    userDTO.loadFromDomain(user);
    if (userDTO.getImageData() != null) {
      String userImageDownloadUrl = userBO.generateImageUrl(userDTO.getId());
      userDTO.setImageUrl(userImageDownloadUrl);
    }
    return ResponseEntity.status(HttpStatus.OK).body(userDTO);
  }

  @Override
  @Operation(
          method = "GET",
          summary = "Get a user image by user identification",
          parameters = @Parameter(ref = "userId"))
  @ApiResponse(
          responseCode = "200",
          description = "OK",
          content = {@Content(mediaType = "image/png", schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "404",
          description = "Not found",
          content = @Content(schema = @Schema(hidden = true)))
  @GetMapping(value = "/image/{userId}", produces = MediaType.IMAGE_PNG_VALUE)
  public ResponseEntity<byte[]> findImageById(@PathVariable Long userId) {
    LOG.debug("UserControllerImpl: Fetching image results with user id {}", userId);
    byte[] image = userBO.findImageById(userId);
    if (image == null || image.length == 0) {
      throw new NotFoundException();
    }
    return ResponseEntity.ok(image);
  }

  @Override
  @Operation(
          method = "PATCH",
          summary = "Edit currently logged in user")
  @ApiResponse(
          responseCode = "204",
          description = "No content",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "409",
          description = "Conflict",
          content = @Content(schema = @Schema(hidden = true)))
  @ApiResponse(
          responseCode = "400",
          description = "Bad Request",
          content = @Content(schema = @Schema(hidden = true)))
  @SecurityRequirement(name = "Authorization")
  @PatchMapping("/details")
  public ResponseEntity<User> update(@RequestBody UserInputDTO userDTO) {
    User currentUser = authBO.getCurrentUser();
    userDTO.setId(currentUser.getId());
    if (userDTO.getEmail() != null) {
      if (userBO.checkForIllegalStrings(userDTO.getEmail(), "email")) {
        throw new BadInputException("Email contains illegal characters or exceeds 100 character length");
      }
      if (userBO.findByEmail(userDTO.getEmail()) != null && !Objects.equals(userDTO.getEmail(), currentUser.getEmail())) {
        throw new AlreadyExistsException(
                "User with email " + userDTO.getEmail() + " already exists"
        );
      }
      currentUser.setEmail(userDTO.getEmail());
    }
    if (userDTO.getPassword() != null && (userBO.checkForIllegalStrings(userDTO.getPassword(), "password"))) {
      if (userBO.checkForIllegalStrings(userDTO.getPassword(), "password")) {
        throw new BadInputException("Password contains illegal characters, exceeds 100 character length, or length is lower than 8");
      }
      currentUser.setPassword(authBO.encryptPassword(userDTO.getPassword()));
    }
    if (userDTO.getUsername() != null) {
      if (userBO.checkForIllegalStrings(userDTO.getUsername(), "username")) {
        throw new BadInputException("Username contains illegal characters or exceeds 20 character length");
      }
      if (userBO.findByUsername(userDTO.getUsername()) != null && !Objects.equals(userDTO.getUsername(), currentUser.getUsername())) {
        throw new AlreadyExistsException(
                "User with username " + userDTO.getUsername() + " already exists"
        );
      }
      currentUser.setUsername(userDTO.getUsername());
    }
    if (userDTO.getBiography() != null && (userBO.checkForIllegalStrings(userDTO.getBiography(), "biography"))) {
        throw new BadInputException("Biography contains illegal characters or exceeds 255 character length");
    }
    LOG.debug("UserControllerImpl: Modifying user data with user id {}", currentUser.getId());
    userBO.save(currentUser);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
  }

  @Override
  @Operation(
          method = "PATCH",
          summary = "Edit currently logged in user image")
  @ApiResponse(
          responseCode = "204",
          description = "No content",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "400",
          description = "Bad Request",
          content = @Content(schema = @Schema(hidden = true)))
  @SecurityRequirement(name = "Authorization")
  @PatchMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<User> updateImageById(
          @RequestParam("image") MultipartFile file) {
    User user = authBO.getCurrentUser();
    if (file.getSize() == 0) {
      throw new BadInputException("A file must be attached to request");
    }
    if (file.getSize() > 65535) {
      throw new BadInputException("File is too big. Max size allowed: 65535kb");
    }
    if (!Objects.equals(file.getContentType(), "image/png")
            && !Objects.equals(file.getContentType(), "image/jpeg")) {
      throw new BadInputException("File must be png or jpg");
    }
    try {
      user.setImageData(ImageUtil.compressImage(file.getBytes()));
    } catch (IOException e) {
      throw new BadInputException(e);
    }
    LOG.debug("UserControllerImpl: Modifying image data with user id {}", user.getId());
    userBO.save(user);
    return ResponseEntity.noContent().build();
  }

  @Operation(
          method = "PATCH",
          summary = "Promote user to admin role")
  @ApiResponse(
          responseCode = "204",
          description = "No Content",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @PatchMapping("/promote/{userId}")
  @SecurityRequirement(name = "Authorization")
  public ResponseEntity<User> promoteUser(@PathVariable Long userId) {
    LOG.debug("UserControllerImpl: Promoting user with id {}", userId);
    userBO.promoteUser(userId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{userId}")
  @Operation(
          method = "DELETE",
          summary = "Delete user")
  @ApiResponse(
          responseCode = "204",
          description = "No content",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "403",
          description = "Forbidden",
          content = @Content(schema = @Schema(hidden = true)))
  @ApiResponse(
          responseCode = "401",
          description = "Unauthorized",
          content = {@Content(schema = @Schema(hidden = true))})
  @ApiResponse(
          responseCode = "404",
          description = "Not Found",
          content = @Content(schema = @Schema(hidden = true)))
  @SecurityRequirement(name = "Authorization")
  public ResponseEntity<User> delete(@PathVariable Long userId) {
    User currentUser = authBO.getCurrentUser();
    if (!Objects.equals(currentUser.getId(), userId) && currentUser.getRole() != Role.ADMIN) {
      throw new ForbiddenException("Operation not allowed");
    }
    if (userBO.findOne(userId) == null) {
      throw new NotExistingIdException(
              "User with id " + userId + " does not exist"
      );
    }
    LOG.debug("UserControllerImpl: Deleting user with id {}", userId);
    userBO.delete(userId);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).body(null);
  }
}
