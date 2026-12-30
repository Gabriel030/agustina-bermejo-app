package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.function.Consumer;

@Service
public class OfferingImageRecorder {

    private final CourseRepository courseRepository;
    private final ProgramRepository programRepository;
    private final FileStorageService fileStorageService;
    private final TransactionBoundFileCleanup fileCleanup;

    public OfferingImageRecorder(CourseRepository courseRepository, ProgramRepository programRepository,
                                 FileStorageService fileStorageService, TransactionBoundFileCleanup fileCleanup) {
        this.courseRepository = courseRepository;
        this.programRepository = programRepository;
        this.fileStorageService = fileStorageService;
        this.fileCleanup = fileCleanup;
    }

    @Transactional
    public void replaceCourseImage(Long courseId, MultipartFile file) {
        var course = courseRepository.findById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        replace(course.getImagePath(), file, course::setImagePath);
    }

    @Transactional
    public void removeCourseImage(Long courseId) {
        var course = courseRepository.findById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        remove(course.getImagePath(), course::setImagePath);
    }

    @Transactional
    public void replaceProgramImage(Long programId, MultipartFile file) {
        var program = programRepository.findById(programId).orElseThrow(() -> new ProgramNotFoundException(programId));
        replace(program.getImagePath(), file, program::setImagePath);
    }

    @Transactional
    public void removeProgramImage(Long programId) {
        var program = programRepository.findById(programId).orElseThrow(() -> new ProgramNotFoundException(programId));
        remove(program.getImagePath(), program::setImagePath);
    }

    private void replace(String previousPath, MultipartFile file, Consumer<String> assign) {
        String path = fileStorageService.storeOfferingImage(file);
        fileCleanup.deleteIfRolledBack(path);
        if (previousPath != null) {
            fileCleanup.deleteAfterCommit(previousPath);
        }
        assign.accept(path);
    }

    private void remove(String previousPath, Consumer<String> assign) {
        if (previousPath != null) {
            assign.accept(null);
            fileCleanup.deleteAfterCommit(previousPath);
        }
    }
}
