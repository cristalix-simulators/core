package dev.matswuuu.simulator.world.command;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Pins the tar {@link UploadMapCommand#writeArchive} writes, and above all its record padding.
 *
 * <p>The defect this exists for is the reason it reads the archive as raw bytes rather than as
 * something it extracts. {@code finish()} used to pad the output out to a 10240 byte record out of a
 * 512 byte zero buffer, asking the sink for up to 9728 bytes the buffer did not hold. Against the
 * {@code ZstdOutputStream} this command really writes through, that raises nothing at all: zstd-jni's
 * {@code write(byte[], int, int)} overrides the {@link java.io.OutputStream} one with no bounds check,
 * computing {@code off + len} and passing it to a native {@code compressStream}, so up to 9 KiB of
 * whatever followed the buffer in the JVM heap went into an archive that was then compressed and
 * uploaded to a public url. And it was quiet twice over. The leak is invisible in the archive's length,
 * which is a record multiple either way, and the same unchanged folder produced two different archives,
 * because what leaked past the buffer was whatever the heap held at the time.
 *
 * <p>So the assertions here are on the exact bytes the sink receives, at fixture sizes chosen to land on
 * several different record remainders, and the same folder is archived twice and compared. Both properties
 * break together under the old padding and hold together under the new one, and neither can be seen by
 * extracting what comes out of the other end.
 *
 * <p>The compressor is not part of this test and cannot be. {@code writeArchive} takes the sink as a
 * parameter precisely so the tar bytes are reachable, and the padding is the writer's own output rather
 * than anything a compressor does to it: what matters is what the writer <em>asked for</em>, which a sink
 * that bounds checks turns into an exception and a sink that does not turns into a leak.
 */
class UploadMapCommandArchiveTest {

    /** GNU tar's blocking factor, and what the output is padded to a multiple of. */
    private static final int RECORD_SIZE = 10240;
    private static final int BLOCK_SIZE = 512;
    /** The two zero blocks that end every archive, and are written before the pad is worked out. */
    private static final int TRAILER = 2 * BLOCK_SIZE;
    /** The header block of the single top level directory entry every archive opens with. */
    private static final int ROOT_DIRECTORY = BLOCK_SIZE;
    /** What a file costs on top of its own size: one header block. */
    private static final int FILE_OVERHEAD = BLOCK_SIZE;
    /** What a nested directory costs: one header block. */
    private static final int DIRECTORY_OVERHEAD = BLOCK_SIZE;
    private static final String ROOT = "world";

    private static final String COMPRESSOR_CLASS = "com.github.luben.zstd.ZstdOutputStream";

    @TempDir
    Path workspace;

    /**
     * {@code UploadMapCommand} hands its compressing sink to {@code writeArchive}, so the verifier has to
     * load {@link com.github.luben.zstd.ZstdOutputStream} to link the class at all. The only artifact
     * carrying it is {@code gg.cristalix:diamondpaper}, which {@code plugin} declares
     * {@code compileOnlyApi}: that reaches the test compile classpath and not the test runtime one, so the
     * class cannot be linked here and every assertion below would fail on the link rather than on anything
     * it is about. Skipped with the reason rather than failed, so the class is armed the moment the
     * compressor is visible to {@code :plugin:test} at runtime.
     */
    @BeforeAll
    static void compressorIsOnTheTestRuntimeClasspath() {
        assumeTrue(UploadMapCommandArchiveTest.class.getClassLoader()
                        .getResource(COMPRESSOR_CLASS.replace('.', '/') + ".class") != null,
                COMPRESSOR_CLASS + " is not on the :plugin test runtime classpath, so "
                        + UploadMapCommand.class.getName() + " cannot even be linked. It arrives only "
                        + "transitively through gg.cristalix:diamondpaper, which plugin declares "
                        + "compileOnlyApi, and which therefore reaches the test compile classpath but not the "
                        + "test runtime one. Putting the compressor on the test runtime classpath is a "
                        + "plugin/build.gradle.kts change, out of scope for the fix this test accompanies.");
    }

    /**
     * An empty file: 1024 bytes of content, so 2048 including the trailer and a pad of 8192 out of a
     * 512 byte buffer. Nearly the whole record, and the largest pad of any fixture here.
     */
    @Test
    void padsTheTrailingRecordWithRealZerosForAnEmptyFile() throws IOException {
        Path world = folder("empty");
        Files.write(world.resolve("empty.dat"), new byte[0]);

        assertWellFormed("a world folder holding one empty file", archive(world),
                ROOT_DIRECTORY + FILE_OVERHEAD);
    }

    /**
     * A one byte file and an exact block multiple, side by side.
     *
     * <p>Both cost the same 512 bytes of payload and so land on the same remainder, which is the reason to
     * hold them together: a padding rule that keyed on a file's size rather than on how far the writer had
     * got would give the two different answers, and a fixture of only one of them could not tell those two
     * rules apart.
     */
    @Test
    void padsTheTrailingRecordWithRealZerosForOneByteAndExactBlockFiles() throws IOException {
        Path oneByte = folder("one-byte");
        Files.write(oneByte.resolve("one.dat"), new byte[1]);
        Path exactBlock = folder("exact-block");
        Files.write(exactBlock.resolve("block.dat"), new byte[BLOCK_SIZE]);

        assertWellFormed("a one byte file", archive(oneByte),
                ROOT_DIRECTORY + FILE_OVERHEAD + BLOCK_SIZE);
        assertWellFormed("an exact block multiple", archive(exactBlock),
                ROOT_DIRECTORY + FILE_OVERHEAD + BLOCK_SIZE);
    }

    /**
     * A nested directory holding a non ASCII file name: 2560 bytes of content, so a third remainder, and
     * the only fixture whose name is not plain ASCII. The name is asserted separately, because a writer
     * that mangled or dropped it would still pad correctly and still pass every length assertion.
     */
    @Test
    void padsTheTrailingRecordWithRealZerosForANestedNonAsciiEntry() throws IOException {
        Path world = folder("nested");
        Path region = Files.createDirectories(world.resolve("region"));
        String fileName = "карта.dat";
        Files.write(region.resolve(fileName), bytes(1024));

        byte[] archive = archive(world);

        assertWellFormed("a nested directory with a non ASCII name", archive,
                ROOT_DIRECTORY + DIRECTORY_OVERHEAD + FILE_OVERHEAD + 2 * BLOCK_SIZE);
        assertContains(archive, (ROOT + "/region/" + fileName).getBytes(StandardCharsets.UTF_8),
                "the non ASCII entry name, which fits inside the 100 byte name field and is therefore written "
                        + "there verbatim, has to appear in the archive as its UTF-8 bytes");
        assertContains(archive, (ROOT + "/region/").getBytes(StandardCharsets.UTF_8),
                "the nested directory is an entry of its own, named with the trailing separator that is what "
                        + "tells an extractor it is a directory");
    }

    /**
     * The one size family the old padding got right, and the one just past it.
     *
     * <p>{@code finish()} writes the two block trailer <em>before</em> it works out how far into a record it
     * is, so the offset it pads from is the content plus 1024. 8704 bytes of payload make that 9728, whose
     * pad is exactly 512 — the one length a 512 byte zero buffer can satisfy, and therefore the only
     * alignment at which the old code did not read past the end of it. 8192 bytes make it exactly 10240,
     * so nothing is written at all and the archive ends on the boundary by itself. Pinning both says the
     * fix left the one safe alignment alone and did not start writing a pad where there is nothing to pad.
     */
    @Test
    void writesNoPadWhenTheTrailerLandsOnARecordBoundaryAndAWholeBlockWhenItIsOneShort() throws IOException {
        Path aligned = folder("aligned");
        Files.write(aligned.resolve("boundary.dat"), bytes(8192));
        Path oneBlockShort = folder("one-block-short");
        Files.write(oneBlockShort.resolve("just-under.dat"), bytes(8704));

        assertWellFormed("content whose trailer lands on a record boundary", archive(aligned),
                ROOT_DIRECTORY + FILE_OVERHEAD + 16 * BLOCK_SIZE);
        assertWellFormed("content one block short of that boundary", archive(oneBlockShort),
                ROOT_DIRECTORY + FILE_OVERHEAD + 17 * BLOCK_SIZE);
    }

    /**
     * A file larger than half a record, so the pad is a small fraction of one instead of most of it, and
     * the writer's arithmetic is not being carried by a single convenient alignment. It is also the only
     * fixture whose total length differs, since everything smaller lands on the same boundary.
     */
    @Test
    void padsTheTrailingRecordWithRealZerosForALargeFile() throws IOException {
        Path world = folder("large");
        Files.write(world.resolve("region.dat"), bytes(512 * 1024 + 1));

        assertWellFormed("a 512k + 1 byte file", archive(world),
                ROOT_DIRECTORY + FILE_OVERHEAD + 1025 * BLOCK_SIZE);
    }

    /**
     * The same unchanged folder archived twice is the same bytes.
     *
     * <p>This is what {@code Files.walk(...).sorted()} is in the writer for, and it is what the old padding
     * destroyed without any signature of damage: both archives were a record multiple long, both were
     * accepted, and they differed because the bytes past the end of the pad buffer were whatever the heap
     * held at the time — two runs of one folder came out 1313 and 1320 bytes compressed. A reproducibility
     * claim that nothing asserts is not a claim.
     */
    @Test
    void archivesTheSameUnchangedFolderToTheSameBytesTwice() throws IOException {
        Path world = folder("reproducible");
        Files.createDirectories(world.resolve("region"));
        Files.write(world.resolve("level.dat"), bytes(4096));
        Files.write(world.resolve("region").resolve("r.0.0.mca"), bytes(2048));

        byte[] first = archive(world);
        byte[] second = archive(world);

        int content = ROOT_DIRECTORY + FILE_OVERHEAD + 8 * BLOCK_SIZE
                + DIRECTORY_OVERHEAD + FILE_OVERHEAD + 4 * BLOCK_SIZE;
        assertWellFormed("the first run", first, content);
        assertArrayEquals(first, second,
                "two archives of one unchanged folder differ only if something other than the folder went "
                        + "into them, and what used to: the record pad was read past the end of a block sized "
                        + "zero buffer, and the compressor did not object");
    }

    /**
     * Every fixture above, and the record remainders they land on.
     *
     * <p>Each one's length and zero properties are asserted on its own already; this is what pins that they
     * are several <em>different</em> offsets rather than one alignment repeated. A padding defect that only
     * shows up at particular offsets, which is exactly what this one was, is invisible to a suite that
     * happens to test one — and the archive's own length cannot reveal it either, because a pad of a whole
     * record and no pad at all produce the same total. So each fixture's remainder is worked out here from
     * the content the fixture is known to hold, and asserted to be the set of offsets this suite covers.
     */
    @Test
    void coversSeveralDistinctRecordRemainders() throws IOException {
        record Fixture(String folder, long content) {
        }

        Fixture[] fixtures = {
                new Fixture("remainder-0", ROOT_DIRECTORY + FILE_OVERHEAD + 16 * BLOCK_SIZE),
                new Fixture("remainder-512", ROOT_DIRECTORY + FILE_OVERHEAD + 17 * BLOCK_SIZE),
                new Fixture("remainder-2048", ROOT_DIRECTORY + FILE_OVERHEAD),
                new Fixture("remainder-2560", ROOT_DIRECTORY + FILE_OVERHEAD + BLOCK_SIZE),
                new Fixture("remainder-3072", ROOT_DIRECTORY + FILE_OVERHEAD + 2 * BLOCK_SIZE),
                new Fixture("remainder-3584", ROOT_DIRECTORY + DIRECTORY_OVERHEAD + FILE_OVERHEAD + 2 * BLOCK_SIZE),
                new Fixture("remainder-4608", ROOT_DIRECTORY + FILE_OVERHEAD + 1025 * BLOCK_SIZE),
        };

        Set<Integer> remainders = new LinkedHashSet<>();
        for (Fixture fixture : fixtures) {
            Path world = folder(fixture.folder());
            // One file per fixture, sized so that the content above is what the writer has to produce: the
            // payload is everything the content has left over the root directory and one header block.
            int payload = (int) (fixture.content() - ROOT_DIRECTORY - FILE_OVERHEAD);
            Files.write(world.resolve("data.bin"), bytes(payload));

            byte[] archive = archive(world);
            assertWellFormed(fixture.folder(), archive, fixture.content());
            remainders.add(remainderOf(fixture.content()));
        }

        assertEquals(Set.of(0, 512, 2048, 2560, 3072, 3584, 4608), remainders,
                "a suite that tested one record alignment would miss a padding defect at every other offset, "
                        + "and that is the shape of the defect: the pad is one record minus however far the "
                        + "content and its trailer sat into a record, so every offset asks for a different "
                        + "number of bytes out of a buffer that was one block long");
    }

    // ------------------------------------------------------------------ fixtures

    private Path folder(String name) throws IOException {
        return Files.createDirectories(workspace.resolve(name));
    }

    /** Deterministic content, so a change in a fixture cannot be mistaken for a change in the writer. */
    private static byte[] bytes(int size) {
        byte[] content = new byte[size];
        Arrays.fill(content, (byte) 0x5A);
        return content;
    }

    private static byte[] archive(Path worldFolder) throws IOException {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        UploadMapCommand.writeArchive(sink, worldFolder, ROOT);
        return sink.toByteArray();
    }

    // ---------------------------------------------------------------- assertions

    /**
     * The properties that pin the pad: a length that is the one this content implies, and a trailing run
     * of zeros the length of the trailer and the pad together.
     *
     * <p>The zeros are what slips between the old code's fingers. It satisfied the length rule exactly —
     * the total was a record multiple either way, because a pad read out of a short buffer still lands the
     * offset on the same boundary — and it put heap into the bytes those same offsets cover. So the zeros
     * are asserted over the trailer and the pad as one run, since they are the same run and the only place
     * a leak is visible.
     */
    private static void assertWellFormed(String what, byte[] archive, long content) {
        int pad = padOf(content);
        assertEquals(content + TRAILER + pad, archive.length,
                () -> what + ": " + content + " bytes of content plus a " + TRAILER + " byte trailer leave "
                        + remainderOf(content) + " bytes of a record, so the writer owes a pad of " + pad
                        + " bytes and a total of " + (content + TRAILER + pad));

        byte[] tail = Arrays.copyOfRange(archive, archive.length - TRAILER - pad, archive.length);
        assertArrayEquals(new byte[TRAILER + pad], tail,
                () -> what + ": the trailing " + (TRAILER + pad) + " bytes are the two block trailer and the "
                        + "pad, and they have to be zeros. A pad read out of a shorter buffer leaks the JVM "
                        + "heap into an archive that is then compressed and uploaded to a public url, without "
                        + "changing the length above by a byte");
    }

    /** How far the content and its trailer sat into a record, which is what the writer pads from. */
    private static int remainderOf(long content) {
        return (int) ((content + TRAILER) % RECORD_SIZE);
    }

    /** The pad the writer owes, and zero when the trailer already landed on a boundary. */
    private static int padOf(long content) {
        int remainder = remainderOf(content);
        return remainder == 0 ? 0 : RECORD_SIZE - remainder;
    }

    private static void assertContains(byte[] archive, byte[] expected, String what) {
        assertTrue(indexOf(archive, expected) >= 0, what + ", and it does not");
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int start = 0; start <= haystack.length - needle.length; start++) {
            for (int offset = 0; offset < needle.length; offset++) {
                if (haystack[start + offset] != needle[offset]) {
                    continue outer;
                }
            }
            return start;
        }
        return -1;
    }
}