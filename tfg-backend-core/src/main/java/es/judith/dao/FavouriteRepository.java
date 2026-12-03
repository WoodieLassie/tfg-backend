package es.judith.dao;

import es.judith.domain.Favourite;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavouriteRepository
    extends GenericRepository<Favourite, Long>,
        JpaSpecificationExecutor<Favourite> {
  @Query(
      nativeQuery = true,
      value = "SELECT f.*, s.id AS id2, s.name FROM favourites f LEFT JOIN shows s ON f.show_id = s.id WHERE f.user_id = :userId")
  List<Favourite> findAllByUser(@Param("userId") Long userId);
  @Query(
          nativeQuery = true,
          value = "SELECT f.* FROM favourites f WHERE f.user_id = :userId AND f.show_id = :showId"
  )
  Optional<Favourite> findByUserIdAndFavouriteId(@Param("userId") Long userId, @Param("showId") Long showId);
}
