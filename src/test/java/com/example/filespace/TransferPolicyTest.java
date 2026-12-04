package com.example.filespace;

import static com.example.filespace.TestConfigs.FUNC_INGEST;
import static com.example.filespace.TestConfigs.FUNC_SFTP_A_ROOT;
import static com.example.filespace.TestConfigs.FUNC_SFTP_B_OUT;
import static com.example.filespace.config.SpaceDefinition.TEMP_ID;
import static com.example.filespace.config.TransferAction.COPY;
import static com.example.filespace.config.TransferAction.MOVE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.filespace.config.FileSpacesConfig;
import com.example.filespace.config.SpaceDefinition;
import com.example.filespace.config.TransferRule;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FR6.5, FR3.4, FR3.5：許可テーブルの自動生成と判定。 */
class TransferPolicyTest {

    private static final Path ROOT = Path.of("/data");

    private final TransferPolicy policy = TransferPolicy.from(TestConfigs.specConfig(ROOT));

    @Test
    void explicitRulesAreApplied() {
        assertTrue(policy.allows(FUNC_INGEST, FUNC_SFTP_A_ROOT, COPY, FUNC_INGEST));
        assertTrue(policy.allows(FUNC_SFTP_A_ROOT, FUNC_INGEST, MOVE, FUNC_INGEST));
        assertTrue(policy.allows(FUNC_INGEST, FUNC_SFTP_B_OUT, COPY, FUNC_INGEST));
        assertFalse(policy.allows(FUNC_INGEST, FUNC_SFTP_B_OUT, MOVE, FUNC_INGEST));
        assertFalse(policy.allows(FUNC_SFTP_B_OUT, FUNC_INGEST, COPY, FUNC_INGEST));
        assertFalse(policy.allows(FUNC_SFTP_A_ROOT, FUNC_SFTP_B_OUT, COPY, FUNC_SFTP_A_ROOT));
    }

    @Test
    void tempToTempIsGenerated() {
        assertTrue(policy.allows(TEMP_ID, TEMP_ID, COPY, null));
        assertTrue(policy.allows(TEMP_ID, TEMP_ID, MOVE, FUNC_INGEST));
    }

    @Test
    void tempToFunctionIsValidOnlyForCurrentFunction() {
        assertTrue(policy.allows(TEMP_ID, FUNC_INGEST, COPY, FUNC_INGEST));
        assertTrue(policy.allows(FUNC_INGEST, TEMP_ID, MOVE, FUNC_INGEST));
        assertTrue(policy.allows(TEMP_ID, FUNC_SFTP_B_OUT, MOVE, FUNC_SFTP_B_OUT));

        assertFalse(policy.allows(TEMP_ID, FUNC_SFTP_A_ROOT, COPY, FUNC_INGEST));
        assertFalse(policy.allows(FUNC_SFTP_A_ROOT, TEMP_ID, COPY, FUNC_INGEST));
        assertFalse(policy.allows(TEMP_ID, FUNC_INGEST, COPY, null));
    }

    @Test
    void explicitRuleTakesPrecedenceOverGenerated() {
        List<TransferRule> rules = new ArrayList<>(TestConfigs.specTransfers());
        rules.add(TransferRule.of(TEMP_ID, FUNC_INGEST, COPY));
        TransferPolicy withExplicit = TransferPolicy.from(
                new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules));

        assertTrue(withExplicit.allows(TEMP_ID, FUNC_INGEST, COPY, FUNC_INGEST));
        // 明示ルールに MOVE がないので、自動ルールの MOVE は使われない
        assertFalse(withExplicit.allows(TEMP_ID, FUNC_INGEST, MOVE, FUNC_INGEST));
        // 明示ルールには機能IDの条件がない
        assertTrue(withExplicit.allows(TEMP_ID, FUNC_INGEST, COPY, FUNC_SFTP_A_ROOT));
        // 逆向きは自動ルールのまま
        assertTrue(withExplicit.allows(FUNC_INGEST, TEMP_ID, MOVE, FUNC_INGEST));
    }

    @Test
    void hasAnyRuleIgnoresDirection() {
        assertTrue(policy.hasAnyRule(FUNC_SFTP_B_OUT, FUNC_INGEST, FUNC_SFTP_B_OUT));
        assertTrue(policy.hasAnyRule(FUNC_INGEST, FUNC_SFTP_B_OUT, FUNC_INGEST));
        assertFalse(policy.hasAnyRule(FUNC_SFTP_A_ROOT, FUNC_SFTP_B_OUT, FUNC_SFTP_A_ROOT));
        assertFalse(policy.hasAnyRule(TEMP_ID, FUNC_SFTP_A_ROOT, FUNC_INGEST));
    }

    @Test
    void noTempRulesWithoutTempSpace() {
        FileSpacesConfig config = new FileSpacesConfig(
                TestConfigs.baseDirectories(ROOT),
                List.of(SpaceDefinition.function(FUNC_INGEST, "app", "f")),
                List.of());
        TransferPolicy noTemp = TransferPolicy.from(config);

        assertFalse(noTemp.allows(TEMP_ID, TEMP_ID, COPY, FUNC_INGEST));
        assertFalse(noTemp.allows(TEMP_ID, FUNC_INGEST, COPY, FUNC_INGEST));
    }
}
