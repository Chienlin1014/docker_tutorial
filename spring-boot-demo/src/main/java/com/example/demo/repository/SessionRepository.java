package com.example.demo.repository;

import com.example.demo.model.Session;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SessionRepository extends MongoRepository<Session, String> {

    List<Session> findByUserId(Long userId);

    void deleteByUserId(Long userId);
}
