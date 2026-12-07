
package kh.evion.tips.model.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TipsMapper {

    // 전체 게시글 개수 조회
    long count(
            @Param("category") String category,
            @Param("keyword") String keyword);

    // 게시글 목록 조회
    List<Map<String, Object>> list(
            @Param("category") String category,
            @Param("keyword") String keyword,
            @Param("sortType") String sortType,
            @Param("offset") long offset);

    // 대표 게시글, 에디터 추천 조회
    List<Map<String, Object>> highlights(
            @Param("type") String type);

    // 게시글 상세 조회
    Map<String, Object> detail(
            @Param("id") long id);
}





