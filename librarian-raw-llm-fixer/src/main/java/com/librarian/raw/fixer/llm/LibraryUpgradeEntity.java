package com.librarian.raw.fixer.llm;

import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Setter
@Getter
public class LibraryUpgradeEntity {

    private String groupId;

    private String artifactId;

    private String originalVersion;

    private String upgradedVersion;

    @Override
    public String toString() {
        return "LibraryUpgradeEntity{" + "groupId='" + groupId + '\'' +
                ", artifactId='" + artifactId + '\'' +
                ", originalVersion='" + originalVersion + '\'' +
                ", upgradedVersion='" + upgradedVersion + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        LibraryUpgradeEntity that = (LibraryUpgradeEntity) o;
        return Objects.equals(groupId, that.groupId) && Objects.equals(artifactId, that.artifactId)
                && Objects.equals(originalVersion, that.originalVersion) && Objects.equals(upgradedVersion, that.upgradedVersion);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(groupId);
        result = 31 * result + Objects.hashCode(artifactId);
        result = 31 * result + Objects.hashCode(originalVersion);
        result = 31 * result + Objects.hashCode(upgradedVersion);
        return result;
    }

    public String getLibraryName() {
        return groupId + ":" + artifactId;
    }
}
