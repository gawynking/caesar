package com.caesar;

import com.caesar.service.TaskTemplateCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskTemplateCatalogTest {
    private final TaskTemplateCatalog catalog = new TaskTemplateCatalog();

    @Test
    void allResourceTemplatesPassTheirOwnFormatCheck() {
        catalog.list().forEach(item -> assertDoesNotThrow(() ->
                catalog.validate((Integer) item.get("engine"), (String) item.get("script")),
                String.valueOf(item.get("templateType"))));
    }

    @Test
    void changedStructureOrUnknownPlaceholderIsRejected() {
        String hive = catalog.load(101);
        assertThrows(IllegalArgumentException.class, () -> catalog.validate(101, hive.replace("### Part Two", "### Removed")));
        assertThrows(IllegalArgumentException.class, () -> catalog.validate(101, hive + "\nSELECT {{unknown_value}};"));
        assertThrows(IllegalArgumentException.class, () -> catalog.validate(103, hive));
    }
}
