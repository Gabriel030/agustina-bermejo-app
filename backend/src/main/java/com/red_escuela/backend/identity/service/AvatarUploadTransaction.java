package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.TransactionBoundFileCleanup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AvatarUploadTransaction {
    private final FileStorageService fileStorageService;
    private final TransactionBoundFileCleanup transactionBoundFileCleanup;
    private final CurrentPersonService currentPersonService;
    private final PersonRepository personRepository;

    public AvatarUploadTransaction(FileStorageService fileStorageService, TransactionBoundFileCleanup transactionBoundFileCleanup,
                                   CurrentPersonService currentPersonService,
                                   PersonRepository personRepository) {
        this.fileStorageService = fileStorageService;
        this.transactionBoundFileCleanup = transactionBoundFileCleanup;
        this.currentPersonService = currentPersonService;
        this.personRepository = personRepository;
    }

    @Transactional
    public void upload(MultipartFile file) {
        Person person = currentPersonService.resolveCurrentPerson();
        String previousPath = person.getAvatarPath();
        String path = fileStorageService.storeAvatar(person.getId(), file);
        transactionBoundFileCleanup.deleteIfRolledBack(path);
        if (previousPath != null && !previousPath.equals(path)) {
            transactionBoundFileCleanup.deleteAfterCommit(previousPath);
        }
        person.setAvatarPath(path);
        personRepository.save(person);
    }

    @Transactional
    public void remove() {
        Person person = currentPersonService.resolveCurrentPerson();
        String previousPath = person.getAvatarPath();
        if (previousPath == null) {
            return;
        }
        person.setAvatarPath(null);
        personRepository.save(person);
        transactionBoundFileCleanup.deleteAfterCommit(previousPath);
    }
}
