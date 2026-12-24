package space.pawswap.bigsister

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import space.pawswap.bigsister.rust.AppState
import space.pawswap.bigsister.rust.UserProfile

class RustRepository (private val engine: AppState ) {
        // Means that each functions run one at a time, and calls are run off the main thread
        private val serial = Dispatchers.Default.limitedParallelism(1)
        private val _users = MutableStateFlow(engine.getAllKnownUsers())
        val users = _users.asStateFlow()

        fun queueUpdateDisplayName(name: String) {
                engine.queueUpdateDisplayName(name)
                // not very efficient...
                _users.value.find({it.uuid == engine.getSelfUuid()})
        }
}

data class BigSisterUIState(
        val users: List<UserProfile>
)