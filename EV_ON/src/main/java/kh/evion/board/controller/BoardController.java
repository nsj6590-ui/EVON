

package kh.evion.board.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import kh.evion.board.model.mapper.BoardMapper;
import kh.evion.member.model.vo.Member;

@Controller
public class BoardController {

private final BoardMapper boardMapper;

public BoardController(BoardMapper boardMapper) {
    this.boardMapper = boardMapper;
}



// 자유게시판 페이지
@GetMapping({"/community", "/board/list"})
public String community() {
    return "views/board/list";
}



// 게시글 목록
@GetMapping("/board/data")
@ResponseBody
public Map<String, Object> list(HttpSession session) {

    Member user = (Member) session.getAttribute("loginUser");
    List<Map<String, Object>> posts = boardMapper.list();

    
    boolean loggedIn = false;

    if (user != null && user.getId() != null) {
        loggedIn = true;
    }
    for (Map<String, Object> post : posts) {
        boolean owned = false;
        if (loggedIn) {
            owned = user.getId().equals(post.get("writer"));
        }

        
        post.put("owned", owned);
        post.remove("writer");
    }

    Map<String, Object> result = new HashMap<>();

    result.put("posts", posts);
    result.put("loggedIn", loggedIn);

    return result;
}




// 최신 게시글
@GetMapping("/board/latest")
@ResponseBody
public List<Map<String, Object>> latest() {
    return boardMapper.latest();
}




// 상세 게시글을 열 때 조회수 증가 (비회원도 조회 가능)
@Transactional
@PostMapping("/board/data/{id}/view")
@ResponseBody
public Map<String, Long> view(@PathVariable("id") long id) {
    if (id <= 0 || boardMapper.increaseViews(id) == 0) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    Long views = boardMapper.getViews(id);
    if (views == null) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    return Map.of("views", views);
}

// 게시글 등록
@PostMapping(value = "/board/data", consumes = "application/json")
@ResponseBody
public void insert(@RequestBody Map<String, String> data, HttpSession session) {

    String writer = getWriter(session);
    String title = getTitle(data);
    String content = getContent(data);

    boardMapper.insert(writer, title, content);
}




// 게시글 수정
@PostMapping(value = "/board/data/{id}/edit", consumes = "application/json")
@ResponseBody
public void update(@PathVariable("id") long id, @RequestBody Map<String, String> data, HttpSession session) {

    String writer = getWriter(session);
    String title = getTitle(data);
    String content = getContent(data);

    int count = boardMapper.update(id, writer, title, content);

    if (count == 0) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}




// 게시글 삭제
@PostMapping(value = "/board/data/{id}/delete", consumes = "application/json")
@ResponseBody
public void delete(@PathVariable("id") long id, HttpSession session) {

    String writer = getWriter(session);
    int count = boardMapper.delete(id, writer);

    if (count == 0) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}





// 댓글 목록은 비회원도 읽을 수 있음
@GetMapping("/board/data/{id}/comments")
@ResponseBody
public Map<String, Object> comments(@PathVariable("id") long id, HttpSession session) {
    if (id <= 0 || boardMapper.getViews(id) == null) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    Member user = (Member) session.getAttribute("loginUser");
    boolean loggedIn = user != null && user.getId() != null;
    List<Map<String, Object>> comments = boardMapper.comments(id);

    for (Map<String, Object> comment : comments) {
        comment.put("owned", loggedIn && user.getId().equals(comment.get("writer")));
        comment.remove("writer");
    }
    return Map.of("comments", comments, "loggedIn", loggedIn);
}

// 댓글 등록: 작성자는 클라이언트의 값이 아닌 로그인 세션에서 확인
@PostMapping(value = "/board/data/{id}/comments", consumes = "application/json")
@ResponseBody
public void addComment(@PathVariable("id") long id, @RequestBody Map<String, String> data, HttpSession session) {
    String writer = getCommentWriter(session);
    String content = data == null ? null : data.get("content");
    if (content == null || content.isBlank()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "댓글을 입력해 주세요.");
    }
    content = content.strip();
    if (content.getBytes(StandardCharsets.UTF_8).length > 2000) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "댓글이 너무 깁니다.");
    }
    if (id <= 0 || boardMapper.getViews(id) == null) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    if (boardMapper.insertComment(id, writer, content) == 0) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}

// 본인이 작성한 댓글만 삭제
@PostMapping(value = "/board/data/{id}/comments/{commentId}/delete", consumes = "application/json")
@ResponseBody
public void removeComment(@PathVariable("id") long id,
                          @PathVariable("commentId") long commentId, HttpSession session) {
    String writer = getCommentWriter(session);
    if (id <= 0 || commentId <= 0 || boardMapper.getViews(id) == null) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    if (boardMapper.deleteComment(id, commentId, writer) == 0) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}

private String getCommentWriter(HttpSession session) {
    Member user = (Member) session.getAttribute("loginUser");
    if (user == null || user.getId() == null || user.getId().isBlank()) {
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    String writer = user.getId();
    if (writer.getBytes(StandardCharsets.UTF_8).length > 30) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
    return writer;
}

// 작성자 확인
private String getWriter(HttpSession session) {

    Member user = (Member) session.getAttribute("loginUser");

    if (user == null || user.getId() == null) {
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    String writer = user.getId();

    if (writer.getBytes(StandardCharsets.UTF_8).length > 15) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "작성자 ID가 너무 깁니다.");
    }
    
    return writer;
}






// 제목 확인
private String getTitle(Map<String, String> data) {

    String title = data.get("title");

    if (title == null || title.trim().isEmpty()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "제목을 입력해 주세요.");
    }

    title = title.trim();

    if (title.getBytes(StandardCharsets.UTF_8).length > 100) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "제목이 너무 깁니다.");
    }

    return title;
    
    
    
}




// 본문 확인
private String getContent(Map<String, String> data) {

    String content = data.get("content");
    String category = data.get("category");

    if (content == null || content.trim().isEmpty()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용을 입력해 주세요.");
    }
    if (category == null) {
        category = "자유";
    }
    if (!"자유".equals(category) &&
        !"질문".equals(category) &&
        !"후기".equals(category) &&
        !"사진".equals(category) &&
        !"꿀팁".equals(category)) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "카테고리를 확인해 주세요.");
    }

    content = "[" + category + "] " + content.trim();

    if (content.getBytes(StandardCharsets.UTF_8).length > 4000) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용이 너무 깁니다.");
    }

    return content;
}






}