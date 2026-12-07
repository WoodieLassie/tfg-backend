package es.judith.dao;

import es.judith.domain.Comment;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentRepository
    extends GenericRepository<Comment, Long>,
        JpaSpecificationExecutor<Comment> {
  @Query(
      value =
          "SELECT c.*, u.username, c.user_id FROM comments c LEFT JOIN users u ON c.user_id = u.id WHERE c.show_id = :showId",
      nativeQuery = true)
  List<Object[]> findAll(@Param("showId") Long showId);
}
