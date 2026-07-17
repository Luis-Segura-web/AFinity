package com.streamls.helionplay.ui.livetv.models

import com.streamls.helionplay.data.models.livetv.AfinityChannel
import com.streamls.helionplay.data.models.livetv.AfinityProgram

data class ProgramWithChannel(val program: AfinityProgram, val channel: AfinityChannel)
