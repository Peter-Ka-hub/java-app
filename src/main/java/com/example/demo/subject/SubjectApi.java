package com.example.demo.subject;

import com.example.demo.shared.Actor;
import com.example.demo.shared.NotFoundException;

import java.util.UUID;

public interface SubjectApi {
    /**
     * @throws NotFoundException if the subject does not exist
     */
    boolean hasStudent(Actor actor, UUID subjectId, UUID studentId);
}
