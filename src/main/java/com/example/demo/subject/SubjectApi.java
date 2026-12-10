package com.example.demo.subject;

import com.example.demo.shared.NotFoundException;

import java.util.UUID;

public interface SubjectApi {
    /**
     * @throws NotFoundException if the subject does not exist
     */
    boolean hasStudent(UUID subjectId, UUID studentId);
}
