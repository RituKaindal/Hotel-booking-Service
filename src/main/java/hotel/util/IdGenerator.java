package hotel.util;

import java.util.UUID;
import java.util.function.Predicate;

public final class IdGenerator {

    private IdGenerator() {
    }

    // Keep IDs short for API testing and retry if the repository already has the ID.
    // The caller must protect the check and insert against concurrent requests.
    public static String generate(Predicate<String> exists) {
        String id;
        do {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        } while (exists.test(id));
        return id;
    }
}
