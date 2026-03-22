package com.recipiesaver.data.repository

import com.recipiesaver.data.local.FolderDao
import com.recipiesaver.data.local.FolderEntity
import com.recipiesaver.domain.Folder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FolderRepository(private val folderDao: FolderDao) {

    fun getAllFolders(): Flow<List<Folder>> {
        return folderDao.getAllFolders().map { entities -> entities.map { it.toDomain() } }
    }

    suspend fun getFolderById(id: Long): Folder? {
        return folderDao.getFolderById(id)?.toDomain()
    }

    suspend fun insertFolder(name: String, sortOrder: Int): Long {
        return folderDao.insert(FolderEntity(name = name, sortOrder = sortOrder))
    }

    suspend fun updateFolder(folder: Folder) {
        folderDao.update(
            FolderEntity(
                id = folder.id,
                name = folder.name,
                sortOrder = folder.sortOrder
            )
        )
    }

    suspend fun deleteFolder(id: Long) {
        if (id == 1L) return // Cannot delete Favorites folder
        folderDao.deleteById(id)
    }

    suspend fun getFolderCount(): Int = folderDao.getFolderCount()

    private fun FolderEntity.toDomain(): Folder {
        return Folder(
            id = id,
            name = name,
            sortOrder = sortOrder
        )
    }
}
