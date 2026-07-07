package com.ac002.expense.service;

public interface ObjectStorageService {
    void write(String storageKey, byte[] content);
    byte[] read(String storageKey);
}
