package com.zen.calma.domain

enum class CallDecisionType {
  ALLOW,
  BLOCK_SILENTLY
}

data class CallDecision(
  val type: CallDecisionType,
  val skipCallLog: Boolean = false
)

object CallFilterPolicy {

  /**
   * Regla zen de llamadas:
   * - Si el filtro está apagado o la llamada es saliente -> permitir siempre.
   * - Si el número viene oculto/vacío -> silenciar y bloquear.
   * - Si tenemos permiso de contactos -> solo permitir si está guardado en la agenda.
   * - Si no hay permiso de contactos -> Android solo invoca CallScreeningService para
   *   números que NO están en la agenda del sistema, por lo que también se silencia.
   */
  fun evaluateCall(
    filterEnabled: Boolean,
    isIncoming: Boolean,
    incomingNumber: String?,
    hasContactsPermission: Boolean,
    isSavedContact: Boolean,
    hideFromCallLog: Boolean
  ): CallDecision {
    if (!filterEnabled || !isIncoming) {
      return CallDecision(type = CallDecisionType.ALLOW)
    }

    if (incomingNumber.isNullOrBlank()) {
      return CallDecision(
        type = CallDecisionType.BLOCK_SILENTLY,
        skipCallLog = hideFromCallLog
      )
    }

    if (hasContactsPermission) {
      return if (isSavedContact) {
        CallDecision(type = CallDecisionType.ALLOW)
      } else {
        CallDecision(
          type = CallDecisionType.BLOCK_SILENTLY,
          skipCallLog = hideFromCallLog
        )
      }
    }

    return CallDecision(
      type = CallDecisionType.BLOCK_SILENTLY,
      skipCallLog = hideFromCallLog
    )
  }
}
