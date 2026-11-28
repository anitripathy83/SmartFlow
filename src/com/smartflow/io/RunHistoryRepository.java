package com.smartflow.io;

import com.smartflow.engine.RunRecord;
import com.smartflow.exception.DataPersistenceException;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Keeps every finished run in a binary file using Java object serialization,
 * so the history survives restarts of the application.
 */
public class RunHistoryRepository {

    private final File file;
    private final List<RunRecord> records = new ArrayList<RunRecord>();

    public RunHistoryRepository(File file) {
        this.file = file;
    }

    /** Loads the history; a missing file simply means "no history yet". */
    @SuppressWarnings("unchecked")
    public void load() throws DataPersistenceException {
        records.clear();
        if (!file.exists()) {
            return;
        }
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            Object obj = in.readObject();
            if (obj instanceof List) {
                records.addAll((List<RunRecord>) obj);
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Run history file is damaged or unreadable", e);
        } catch (ClassNotFoundException e) {
            throw new DataPersistenceException("Run history was saved by an incompatible version", e);
        } catch (ClassCastException e) {
            throw new DataPersistenceException("Run history file has an unexpected format", e);
        }
    }

    public void save() throws DataPersistenceException {
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeObject(new ArrayList<RunRecord>(records));
        } catch (IOException e) {
            throw new DataPersistenceException("Could not save run history", e);
        }
    }

    public void add(RunRecord record) {
        records.add(record);
    }

    public void addAll(List<RunRecord> list) {
        records.addAll(list);
    }

    public void clear() {
        records.clear();
    }

    public List<RunRecord> getAll() {
        return Collections.unmodifiableList(records);
    }

    public int size() {
        return records.size();
    }
}
