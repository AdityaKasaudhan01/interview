package com.ai.interview.repository;

import com.ai.interview.model.InterviewResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InterviewResultRepository extends JpaRepository<InterviewResult, Long> {

    /**
     * Find a result by its id and the owning username.
     * Returns a single result scoped to the authenticated user.
     */
    java.util.Optional<InterviewResult> findByIdAndUsername(Long id, String username);

    /**
     * All results for a given user, newest first.
     */
    List<InterviewResult> findByUsernameOrderByIdDesc(String username);
}
