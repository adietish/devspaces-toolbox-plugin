/*
 * Copyright (c) 2026 Red Hat, Inc.
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   Red Hat, Inc. - initial API and implementation
 */
package com.redhat.devtools.toolbox.openshift

import com.jetbrains.toolbox.api.core.diagnostics.Logger
import io.fabric8.kubernetes.client.Config

/**
 * Publishes the kubeconfig located by [KubeconfigResolver] into Fabric8's configuration lookup.
 *
 * Fabric8 resolves its kubeconfig via the `kubeconfig` system property and falls back to the
 * `KUBECONFIG` environment var itself. Since Toolbox is a GUI app that may miss shell exports,
 * the value is resolved from the shell instead and then exposed through Fabric8's supported
 * lookup key. Values already configured for Fabric8 always win.
 *
 * This is the only place that knows how Fabric8 is configured; [KubeconfigResolver] only knows
 * where the kubeconfig is.
 */
class Fabric8Kubeconfig(
    private val logger: Logger,
    private val resolver: KubeconfigResolver = KubeconfigResolver(logger)
) {

    /**
     * Makes Fabric8 use the resolved kubeconfig, unless it is already configured.
     */
    suspend fun apply() {
        if (!System.getProperty(KUBECONFIG_PROPERTY).isNullOrBlank()) {
            logger.debug("Fabric8 kubeconfig is already configured via '$KUBECONFIG_PROPERTY'; keeping it")
            return
        }

        val kubeconfig = resolver.resolve() ?: return
        System.setProperty(KUBECONFIG_PROPERTY, kubeconfig)
        logger.debug("Published the resolved KUBECONFIG to Fabric8 via '$KUBECONFIG_PROPERTY'")
    }

    private companion object {
        /** Fabric8's own lookup key: system property first, then the KUBECONFIG environment var. */
        private const val KUBECONFIG_PROPERTY = Config.KUBERNETES_KUBECONFIG_FILE
    }
}
