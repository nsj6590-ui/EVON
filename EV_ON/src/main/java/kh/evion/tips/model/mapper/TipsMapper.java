
package kh.evion.tips.model.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TipsMapper {

    // 게시글 개수
    long count(@Param("category") String category,
               @Param("keyword") String keyword);

    // 게시글 목록
    List<Map<String, Object>> list(@Param("category") String category,
                                   @Param("keyword") String keyword,
                                   @Param("offset") long offset);

    // 추천 게시글
    List<Map<String, Object>> highlights(@Param("type") String type);

    // 게시글 상세
    Map<String, Object> detail(@Param("id") long id);
}
