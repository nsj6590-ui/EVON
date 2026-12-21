
package kh.evion.board.model.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BoardMapper {

    // 게시글 목록
    List<Map<String, Object>> list();
    // 최신 게시글
    List<Map<String, Object>> latest();

    
    
    
    // 게시글 조회수 증가 및 조회
    int increaseViews(@Param("id") long id);
    Long getViews(@Param("id") long id);

    // 게시글 등록
    int insert(@Param("writer") String writer, @Param("title") String title, @Param("content") String content);
    // 게시글 수정
    int update(@Param("id") long id, @Param("writer") String writer, @Param("title") String title, @Param("content") String content);
    // 게시글 삭제
    int delete(@Param("id") long id, @Param("writer") String writer);

    
    
    
    
}
