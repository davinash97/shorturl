package com.shorturl.url.core;

import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.shorturl.url.exception.InvalidTokenException;

public class Base62ServiceTest {
	
	@Test
	void testEncodeDecodeRoundTrip() {
		for (long i = 0; i < 1_000_000; i++) {
			long decoded = Base62Service.decode(Base62Service.encode(i));
			assertEquals(i, decoded, "Failed at value: " + i);
		}
	}

	@Test
	void testEdgeValues() {
		long[] values = {
				0,
				1,
				61,
				62,
				63,
				1000,
				Long.MAX_VALUE
		};

		for (long value : values) {
			assertEquals(value,
					Base62Service.decode(Base62Service.encode(value)),
					"Failed at value: " + value);
		}
	}

	@Test
	void testRandomValues() {
		for (int i = 0; i < 100_000; i++) {
			long value = ThreadLocalRandom.current().nextLong(Long.MAX_VALUE);
			assertEquals(value,
					Base62Service.decode(Base62Service.encode(value)));
		}
	}

	@Test
	void testDecodeOverflowThrowsInvalidTokenException() {
		assertThrows(InvalidTokenException.class, () -> Base62Service.decode("aZl8N0y58M8"));
		assertThrows(InvalidTokenException.class, () -> Base62Service.decode("zzzzzzzzzzzz"));
	}

	@Test
	void testDecodeInvalidInputsThrow() {
		assertThrows(InvalidTokenException.class, () -> Base62Service.decode(null));
		assertThrows(InvalidTokenException.class, () -> Base62Service.decode("  "));
		assertThrows(InvalidTokenException.class, () -> Base62Service.decode("abc$def"));
	}

	@Test
	void testEncodeInvalidInputsThrow() {
		assertThrows(IllegalArgumentException.class, () -> Base62Service.encode(null));
		assertThrows(IllegalArgumentException.class, () -> Base62Service.encode(-1L));
	}
}