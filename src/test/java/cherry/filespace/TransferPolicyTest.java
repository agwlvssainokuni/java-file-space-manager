/*
 * Copyright 2026 agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cherry.filespace;

import static cherry.filespace.TestConfigs.FUNC_INGEST;
import static cherry.filespace.TestConfigs.FUNC_SFTP_A_ROOT;
import static cherry.filespace.TestConfigs.FUNC_SFTP_B_OUT;
import static cherry.filespace.config.SpaceDefinition.TEMP_ID;
import static cherry.filespace.config.TransferAction.COPY;
import static cherry.filespace.config.TransferAction.MOVE;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cherry.filespace.config.FileSpacesConfig;
import cherry.filespace.config.SpaceDefinition;
import cherry.filespace.config.TransferRule;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** FR6.5, FR1.6：許可テーブルは明示ルールだけを持つ。 */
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

    /** FR1.6：@temp を含む自動ルールは生成しない。 */
    @Test
    void noTempRulesAreGenerated() {
        assertFalse(policy.allows(TEMP_ID, TEMP_ID, COPY, null));
        assertFalse(policy.allows(TEMP_ID, TEMP_ID, MOVE, FUNC_INGEST));
        assertFalse(policy.allows(TEMP_ID, FUNC_INGEST, COPY, FUNC_INGEST));
        assertFalse(policy.allows(FUNC_INGEST, TEMP_ID, MOVE, FUNC_INGEST));
        assertFalse(policy.hasAnyRule(TEMP_ID, FUNC_INGEST, FUNC_INGEST));
    }

    /** 明示ルールの判定は、現在の機能IDに左右されない。 */
    @Test
    void currentFunctionIdDoesNotAffectExplicitRules() {
        assertTrue(policy.allows(FUNC_INGEST, FUNC_SFTP_A_ROOT, COPY, null));
        assertTrue(policy.allows(FUNC_INGEST, FUNC_SFTP_A_ROOT, COPY, FUNC_SFTP_B_OUT));
        assertFalse(policy.allows(FUNC_SFTP_A_ROOT, FUNC_SFTP_B_OUT, COPY, null));
    }

    @Test
    void duplicateRulesAreMerged() {
        List<TransferRule> rules = new ArrayList<>();
        rules.add(TransferRule.of(FUNC_INGEST, FUNC_SFTP_B_OUT, COPY));
        rules.add(TransferRule.of(FUNC_INGEST, FUNC_SFTP_B_OUT, MOVE));
        TransferPolicy merged = TransferPolicy.from(
                new FileSpacesConfig(TestConfigs.baseDirectories(ROOT), TestConfigs.specSpaces(), rules));

        assertTrue(merged.allows(FUNC_INGEST, FUNC_SFTP_B_OUT, COPY, FUNC_INGEST));
        assertTrue(merged.allows(FUNC_INGEST, FUNC_SFTP_B_OUT, MOVE, FUNC_INGEST));
        assertFalse(merged.allows(FUNC_SFTP_B_OUT, FUNC_INGEST, MOVE, FUNC_INGEST));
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
