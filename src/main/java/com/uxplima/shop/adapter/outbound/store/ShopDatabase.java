package com.uxplima.shop.adapter.outbound.store;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class ShopDatabase implements AutoCloseable {

    public static final String MIGRATIONS = "db/migration";

    private final Database database;
    private final StorageSettings storage;

    private ShopDatabase(Database database, StorageSettings storage) {
        this.database = database;
        this.storage = storage;
    }

    public static ShopDatabase open(StorageSettings storage, Path dataFolder, List<Migration> migrations) {
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(migrations, "migrations");
        Database opened = storage.open(dataFolder, "uxmShop");
        Consumer<Database> migrate = into -> storage.migrate(into, migrations, "shop");
        StorageCopy.atStart(storage, dataFolder, migrate, opened);
        return new ShopDatabase(opened, storage);
    }

    public String describe() {
        return storage.describe(database);
    }

    public Database database() {
        return database;
    }

    public StorageSettings storage() {
        return storage;
    }

    @Override
    public void close() {
        database.close();
    }
}
